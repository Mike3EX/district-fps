"""Export the open seam_blaster.blend as the Forge model and its palette."""

import json
from pathlib import Path
from random import Random
import struct
import zlib

import bpy
from mathutils import Vector


ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/districtfps"
MODEL_NAME = "seam_blaster"
SWATCH_SIZE = 128
SWATCH_PADDING = 16


def srgb_byte(linear):
    linear = min(max(linear, 0.0), 1.0)
    value = 12.92 * linear if linear <= 0.0031308 else 1.055 * linear ** (1 / 2.4) - 0.055
    return round(255 * value)


def png_chunk(kind, data):
    return (struct.pack(">I", len(data)) + kind + data
            + struct.pack(">I", zlib.crc32(kind + data)))


def swatch_rows(material, noise):
    color = tuple(srgb_byte(channel) for channel in material.diffuse_color[:3])
    metal = material.metallic > 0.5
    cell = 16
    grid_size = SWATCH_SIZE // cell + 1
    mottling = [[noise.randrange(-8, 9) for _ in range(grid_size)] for _ in range(grid_size)]
    flecks = {}
    if metal:
        for _ in range(24):
            x = noise.randrange(SWATCH_PADDING, SWATCH_SIZE - SWATCH_PADDING - 16)
            y = noise.randrange(SWATCH_PADDING, SWATCH_SIZE - SWATCH_PADDING)
            length = noise.randrange(4, 17)
            for distance in range(length):
                flecks[x + distance, y] = round(9 * (1 - distance / length))

    for y in range(SWATCH_SIZE):
        row = bytearray()
        tile_y, remainder_y = divmod(y, cell)
        row_y = remainder_y / cell
        for x in range(SWATCH_SIZE):
            tile_x, remainder_x = divmod(x, cell)
            column_x = remainder_x / cell
            top = mottling[tile_y][tile_x] * (1 - column_x) + mottling[tile_y][tile_x + 1] * column_x
            bottom = mottling[tile_y + 1][tile_x] * (1 - column_x) + mottling[tile_y + 1][tile_x + 1] * column_x
            coating = round(top * (1 - row_y) + bottom * row_y)
            grain = noise.randrange(-3, 4) if metal else noise.randrange(-5, 6)
            change = coating + grain + flecks.get((x, y), 0)
            row.extend(min(max(value + change, 0), 255) for value in color)
        yield bytes(row)


def write_palette(path, materials, swatch_count):
    noise = Random(0)
    swatches = [list(swatch_rows(material, noise)) for material in materials]
    padding = bytes(3 * SWATCH_SIZE * (swatch_count - len(swatches)))
    pixels = b"".join(b"\0" + b"".join(rows) + padding for rows in zip(*swatches))
    header = struct.pack(">IIBBBBB", swatch_count * SWATCH_SIZE, SWATCH_SIZE, 8, 2, 0, 0, 0)
    path.write_bytes(
        b"\x89PNG\r\n\x1a\n"
        + png_chunk(b"IHDR", header)
        + png_chunk(b"IDAT", zlib.compress(pixels))
        + png_chunk(b"IEND", b"")
    )


def texture_point(position, axes, swatch):
    usable = SWATCH_SIZE - 2 * SWATCH_PADDING - 1
    u, v = (SWATCH_PADDING + round(min(max(position[axis] + 0.5, 0.0), 1.0) * usable)
            for axis in axes)
    return (swatch - 1) * SWATCH_SIZE + u, v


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

    lines = []
    texture_points = {}
    vertex_start = 1
    depsgraph = bpy.context.evaluated_depsgraph_get()
    for obj in objects:
        evaluated = obj.evaluated_get(depsgraph)
        mesh = evaluated.to_mesh()
        mesh.calc_loop_triangles()
        lines.append(f"g {obj.name.replace(' ', '_')}")
        positions = [Vector(tuple(round(value, 6) for value in obj.matrix_world @ vertex.co))
                     for vertex in mesh.vertices]
        for x, y, z in positions:
            # Blender's +Y front and +Z up become Minecraft's -Z front and +Y up.
            lines.append(f"v {x + 0.5:.6f} {z + 0.5:.6f} {0.5 - y:.6f}")

        last_swatch = None
        mirrored = obj.matrix_world.to_3x3().determinant() < 0
        for triangle in mesh.loop_triangles:
            indices = list(triangle.vertices)
            if mirrored:
                indices.reverse()
            a, b, c = (positions[index] for index in indices)
            normal = (b - a).cross(c - a)
            # Very small bevel slivers can collapse at OBJ precision.
            if normal.length_squared < 4e-19:
                continue
            material = mesh.materials[triangle.material_index]
            swatch = material_indices[material.name]
            if swatch != last_swatch:
                lines.append(f"usemtl swatch_{swatch}")
                last_swatch = swatch
            normal_axis = max(range(3), key=lambda axis: abs(normal[axis]))
            axes = tuple(axis for axis in range(3) if axis != normal_axis)
            corners = []
            for index in indices:
                point = texture_point(positions[index], axes, swatch)
                uv_index = texture_points.setdefault(point, len(texture_points) + 1)
                corners.append(f"{vertex_start + index}/{uv_index}")
            lines.append("f " + " ".join(corners))
        vertex_start += len(mesh.vertices)
        evaluated.to_mesh_clear()

    texture_lines = [
        f"vt {(u + 0.5) / (swatch_count * SWATCH_SIZE):.8f} {(v + 0.5) / SWATCH_SIZE:.8f}"
        for u, v in texture_points
    ]
    obj = [f"mtllib {MODEL_NAME}.mtl", *texture_lines, *lines]
    (model_folder / f"{MODEL_NAME}.obj").write_text("\n".join(obj) + "\n", encoding="utf-8", newline="\n")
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
