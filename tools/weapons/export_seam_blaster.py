"""Export the open seam_blaster.blend as the Forge model and its palette."""

import json
from pathlib import Path
import struct
import zlib

import bpy


ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/districtfps"
MODEL_NAME = "seam_blaster"
SWATCH_SIZE = 16


def srgb_byte(linear):
    linear = min(max(linear, 0.0), 1.0)
    value = 12.92 * linear if linear <= 0.0031308 else 1.055 * linear ** (1 / 2.4) - 0.055
    return round(255 * value)


def png_chunk(kind, data):
    return (struct.pack(">I", len(data)) + kind + data
            + struct.pack(">I", zlib.crc32(kind + data)))


def write_palette(path, materials, swatch_count):
    # A 16-pixel swatch keeps adjacent colors separate through four mip levels.
    pixels = bytearray()
    for material in materials:
        rgb = bytes(srgb_byte(channel) for channel in material.diffuse_color[:3])
        pixels.extend(rgb * SWATCH_SIZE)
    pixels.extend(bytes(3 * SWATCH_SIZE * (swatch_count - len(materials))))
    scanline = b"\0" + pixels
    header = struct.pack(">IIBBBBB", swatch_count * SWATCH_SIZE, SWATCH_SIZE, 8, 2, 0, 0, 0)
    path.write_bytes(
        b"\x89PNG\r\n\x1a\n"
        + png_chunk(b"IHDR", header)
        + png_chunk(b"IDAT", zlib.compress(scanline * SWATCH_SIZE))
        + png_chunk(b"IEND", b"")
    )


def export():
    objects = sorted(
        (obj for obj in bpy.context.scene.objects if obj.type == "MESH"),
        key=lambda obj: obj.name,
    )
    names = sorted({slot.material.name for obj in objects for slot in obj.material_slots if slot.material})
    if not objects or not names:
        raise ValueError("The scene must contain mesh objects with palette materials.")
    materials = [bpy.data.materials[name] for name in names]
    swatch_count = 1 << (len(materials) - 1).bit_length()
    material_indices = {material.name: index for index, material in enumerate(materials, 1)}

    model_folder = ASSETS / "models/item"
    texture_folder = ASSETS / "textures/item"
    model_folder.mkdir(parents=True, exist_ok=True)
    texture_folder.mkdir(parents=True, exist_ok=True)

    lines = [f"mtllib {MODEL_NAME}.mtl"]
    for index in range(swatch_count):
        lines.append(f"vt {(index + 0.5) / swatch_count:.8f} 0.50000000")
    vertex_start = 1
    depsgraph = bpy.context.evaluated_depsgraph_get()
    for obj in objects:
        evaluated = obj.evaluated_get(depsgraph)
        mesh = evaluated.to_mesh()
        mesh.calc_loop_triangles()
        lines.append(f"g {obj.name.replace(' ', '_')}")
        for vertex in mesh.vertices:
            x, y, z = obj.matrix_world @ vertex.co
            # Blender's +Y front and +Z up become Minecraft's -Z front and +Y up.
            lines.append(f"v {x + 0.5:.6f} {z + 0.5:.6f} {0.5 - y:.6f}")

        last_swatch = None
        mirrored = obj.matrix_world.to_3x3().determinant() < 0
        for triangle in mesh.loop_triangles:
            material = mesh.materials[triangle.material_index]
            swatch = material_indices[material.name]
            if swatch != last_swatch:
                lines.append(f"usemtl swatch_{swatch}")
                last_swatch = swatch
            indices = reversed(triangle.vertices) if mirrored else triangle.vertices
            points = " ".join(f"{vertex_start + index}/{swatch}" for index in indices)
            lines.append(f"f {points}")
        vertex_start += len(mesh.vertices)
        evaluated.to_mesh_clear()

    (model_folder / f"{MODEL_NAME}.obj").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    (model_folder / f"{MODEL_NAME}.mtl").write_text(
        "".join(f"newmtl swatch_{index}\nKd 1 1 1\nmap_Kd #palette\n\n"
                for index in range(1, len(materials) + 1)).rstrip() + "\n",
        encoding="utf-8", newline="\n",
    )
    model = {
        "loader": "forge:obj",
        "model": f"districtfps:models/item/{MODEL_NAME}.obj",
        "automatic_culling": False,
        "emissive_ambient": False,
        "textures": {
            "palette": f"districtfps:item/{MODEL_NAME}",
            "particle": "#palette",
        },
    }
    (model_folder / f"{MODEL_NAME}.json").write_text(
        json.dumps(model, indent=2) + "\n", encoding="utf-8", newline="\n",
    )
    write_palette(texture_folder / f"{MODEL_NAME}.png", materials, swatch_count)


if __name__ == "__main__":
    export()
