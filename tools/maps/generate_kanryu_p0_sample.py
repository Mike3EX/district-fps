"""Generate the Kanryu P0 plaza sample from PR #18 (ea640bc)."""

import argparse
import sys
from pathlib import Path

import bpy
from mathutils import Vector

SOURCE_COMMIT = "ea640bcbb3676968948da885e6c35383966f8fa6"
FLOOR_SURFACE_Y = 65
# Tuples are Forge continuous bounds (min XYZ, max XYZ).
FLOOR = ((-4, 64, -11), (14, 65, 8))
CAP = ((-4, 65, -9), (12, 69, 8))
C0 = ((-3, 65, -4), (3, 68, 4))


def to_blender(point):
    x, y, z = point
    return x, -z, y - FLOOR_SURFACE_Y


def collection(scene, name):
    result = bpy.data.collections.new(name)
    scene.collection.children.link(result)
    return result


def material(name, rgb):
    result = bpy.data.materials.new(name)
    result.diffuse_color = (*rgb, 1)
    result.use_nodes = True
    result.node_tree.nodes.get("Principled BSDF").inputs["Base Color"].default_value = (*rgb, 1)
    return result


def mesh_object(layer, name, vertices, faces=(), edges=()):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, edges, faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    layer.objects.link(obj)
    return obj


def box(layer, name, bounds, surface=None, guides=False):
    (x0, y0, z0), (x1, y1, z1) = bounds
    forge_points = [
        (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
        (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1),
    ]
    faces = [
        (3, 2, 1, 0), (4, 5, 6, 7), (0, 1, 5, 4),
        (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7),
    ]
    obj = mesh_object(layer, name, [to_blender(pt) for pt in forge_points], faces=faces)
    obj["forge_min_xyz"], obj["forge_max_xyz"] = bounds
    if surface is not None:
        obj.data.materials.append(surface)
    if guides:
        obj.display_type = "WIRE"
        obj.show_in_front = True
    return obj


def paint(layer, name, forge_points, surface):
    obj = mesh_object(layer, name, [to_blender(pt) for pt in forge_points], faces=[(0, 3, 2, 1)])
    obj.data.materials.append(surface)
    return obj


def polyline(layer, name, forge_points):
    obj = mesh_object(
        layer, name, [to_blender(pt) for pt in forge_points],
        edges=[(i, i + 1) for i in range(len(forge_points) - 1)],
    )
    obj.show_in_front = True
    return obj


def point_marker(layer, name, point):
    marker = bpy.data.objects.new(name, None)
    layer.objects.link(marker)
    marker.empty_display_type = "PLAIN_AXES"
    marker.empty_display_size = 0.25
    marker.location = to_blender(point)
    marker.show_in_front = True
    marker["forge_xyz"] = point


def build():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.name = "Kanryu P0 - Plaza Corner"
    scene["district_fps_source_commit"] = SOURCE_COMMIT
    scene["axis_mapping"] = "Blender (x, y, z) = Forge (X, -Z, Y - 65)"
    scene.unit_settings.system = "METRIC"
    scene.unit_settings.scale_length = 1

    art = collection(scene, "VIS_P0_SAMPLE")
    reference = collection(scene, "REF_P0_SAMPLE")
    reference.hide_render = True
    review = collection(scene, "REVIEW")
    review.hide_select = True

    concrete = material("01 Road concrete", (0.14, 0.20, 0.25))
    plaza = material("02 Plaza concrete", (0.31, 0.33, 0.29))
    amber = material("03 Boundary yellow", (0.95, 0.64, 0.11))
    metal = material("04 Substation enamel", (0.12, 0.24, 0.30))
    ceramic = material("05 Top panel", (0.30, 0.49, 0.55))

    box(art, "VIS_FLOOR_NORTH", ((-4, 64, -11), (14, 65, -9)), concrete)
    box(art, "VIS_FLOOR_EAST", ((12, 64, -9), (14, 65, 8)), concrete)
    box(art, "VIS_CAP_PAVING", ((-4, 64, -9), (12, 65, 8)), plaza)
    box(art, "VIS_C0_BODY", C0, metal)
    # Review-only paint planes. For a block texture, bake flush to the face.
    y = 65.002
    paint(art, "VIS_CAP_LINE_NORTH", [(-4, y, -9), (12, y, -9), (12, y, -8.84), (-4, y, -8.84)], amber)
    paint(art, "VIS_CAP_LINE_EAST", [(11.84, y, -8.84), (12, y, -8.84), (12, y, 8), (11.84, y, 8)], amber)
    y = 68.002
    for index, z0 in enumerate((-3.2, -1.1, 1.0), start=1):
        paint(art, f"VIS_C0_TOP_PANEL_{index:02d}",
              [(-2.4, y, z0), (2.4, y, z0), (2.4, y, z0 + 1.55), (-2.4, y, z0 + 1.55)], ceramic)

    box(reference, "REF_FLOOR_CROP", FLOOR, guides=True)
    box(reference, "REF_CAP_CROP", CAP, guides=True)
    box(reference, "REF_C0_SOLID", C0, guides=True)
    polyline(reference, "REF_M_AMBER_E_CROP", [(8, 65, -11), (8, 65, -9)])
    polyline(reference, "REF_S_AMBER_E_CROP", [(14, 65, -6), (12, 65, -6)])
    for name, point in {
        "REF_ORIGIN": (0, 65, 0),
        "REF_C0_BLOCK_N": (0.5, 65, -7.5),
        "REF_C0_BLOCK_S": (0.5, 65, 7.5),
        "REF_C0_CLEAR_N": (6.5, 65, -7.5),
        "REF_C0_CLEAR_S": (6.5, 65, 7.5),
    }.items():
        point_marker(reference, name, point)

    camera_data = bpy.data.cameras.new("Preview camera")
    camera = bpy.data.objects.new("REVIEW_CAMERA", camera_data)
    review.objects.link(camera)
    camera.location = (22, 26, 26)
    camera.rotation_euler = (Vector((5, 1.5, 0)) - camera.location).to_track_quat("-Z", "Y").to_euler()
    camera_data.type = "ORTHO"
    camera_data.ortho_scale = 29
    scene.camera = camera
    scene.render.engine = "BLENDER_WORKBENCH"
    scene.render.resolution_x = 1240
    scene.render.resolution_y = 960
    scene.render.resolution_percentage = 100
    shading = scene.display.shading
    shading.light = "STUDIO"
    shading.color_type = "MATERIAL"
    shading.show_shadows = True
    shading.show_cavity = True
    shading.cavity_type = "BOTH"
    shading.background_type = "WORLD"
    return scene


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, required=True, help="Destination .blend file")
    args = parser.parse_args(sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else [])
    if not bpy.app.background:
        parser.error("Run from a fresh Blender process in background mode")
    if args.output.suffix.lower() != ".blend":
        parser.error("--output must end in .blend")
    output = args.output.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    build()
    bpy.ops.wm.save_as_mainfile(filepath=str(output), compress=True)
    print(f"Saved {output} ({SOURCE_COMMIT})")


if __name__ == "__main__":
    main()
