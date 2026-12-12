import math, sys, os, random as R, bpy, numpy as np
from math import sin, cos, pi, sqrt, floor, exp
from mathutils import Vector
from collections import defaultdict

scene_name = sys.argv[1]
if scene_name not in (
    "valley",
    "valley-phone",
    "valley-tablet",
    "nether",
    "sky",
    "end",
):
    raise ValueError("Choose valley, valley-phone, valley-tablet, nether, sky or end")
phone = scene_name == "valley-phone"
tablet = scene_name == "valley-tablet"
world = scene_name.split("-")[0]
W = int(sys.argv[2])
samples = int(sys.argv[3])
R.seed(130)
np.random.seed(42)
bpy.ops.wm.read_factory_settings(use_empty=True)
s = bpy.context.scene
s.render.engine = "CYCLES"
s.cycles.samples = samples
s.cycles.max_bounces = 4
s.cycles.diffuse_bounces = 2
s.cycles.glossy_bounces = 2
s.cycles.use_denoising = True
s.cycles.use_adaptive_sampling = True
s.cycles.adaptive_threshold = 0.03
s.render.resolution_x = W
s.render.resolution_y = round(W * 2 if phone else W * 0.935 if tablet else W * 9 / 16)
s.render.resolution_percentage = 100
s.render.image_settings.file_format = "WEBP"
s.render.image_settings.quality = 93
s.render.filepath = os.path.abspath(scene_name + ".webp")
s.view_settings.view_transform = "AgX"
s.view_settings.look = "AgX - Medium High Contrast"
p = bpy.context.preferences.addons["cycles"].preferences
if os.getenv("TLR_DEVICE", "CPU") == "OPTIX":
    p.compute_device_type = "OPTIX"
    p.get_devices()
    for d in p.devices:
        d.use = d.type == "OPTIX"
    s.cycles.device = "GPU"


def rgb(h):
    return tuple((v / 255.0) ** 2.2 for v in bytes.fromhex(h)) + (1.0,)


materials = {}
geo = defaultdict(lambda: [[], [], []])


def material(id, col, f=0.2, glow=0, rough=0.85, style=""):
    m = bpy.data.materials.new(id)
    m.use_nodes = True
    n = m.node_tree.nodes
    link = m.node_tree.links.new
    bs = n.get("Principled BSDF")
    bs.inputs["Roughness"].default_value = rough
    if rough > 0.2:
        bs.inputs["Specular IOR Level"].default_value = 0.14
    color = rgb(col)
    if f:
        pix = np.ones((16, 16, 4), dtype=np.float32)
        # Generate each original 16 by 16 tile as a linear-colour material.
        rng = np.random.default_rng(len(materials) + 23)
        coarse = rng.normal(size=(8, 8)).repeat(2, axis=1).repeat(2, axis=0)
        seed = rng.normal(size=(16, 16)) * 0.69 + coarse * 0.56
        if style == "bark":
            seed += rng.normal(size=(1, 16)) * 0.82
        if style == "plank":
            seed[::4, :] -= 1.6
            seed[1::4, :] += 0.65
            for i in range(4):
                seed[i * 4 : i * 4 + 4, (2 + i * 7) % 16] -= 2
        if style == "stone":
            seed[::8, :] -= 1.7
            for i in range(2):
                seed[i * 8 : i * 8 + 8, (2 + i * 8) % 16] -= 1.65
        pix[:, :, :3] = color[:3]
        if style == "grass":
            for i, k in enumerate(rng.integers(2, 6, size=16)):
                pix[16 - k :, i, :3] = rgb("76ab38")[:3]
                if i % 4 == 0:
                    pix[16 - k, i, :3] = rgb("526b20")[:3]
            pix[3, 5, :3] = pix[6, 10, :3] = pix[9, 15, :3] = rgb("878678")[:3]
        if style == "birch":
            for yy, xx in [(2, 1), (4, 7), (9, 2), (11, 12), (15, 5)]:
                pix[yy, xx : xx + 4, :3] = rgb("3b3430")[:3]
                pix[yy - 1, xx : xx + 2, :3] = rgb("4e4438")[:3]
        if style == "leaf":
            seed[seed < -0.85] -= 0.95
        pix[:, :, :3] *= np.clip(1 + seed[:, :, None] * f, 0.08, 1.9)
        im = bpy.data.images.new(id, width=16, height=16, float_buffer=True)
        im.colorspace_settings.name = "Non-Color"
        im.pixels.foreach_set(pix.ravel())
        tex = n.new("ShaderNodeTexImage")
        tex.image = im
        tex.interpolation = "Closest"
        tex.extension = "REPEAT"
        link(tex.outputs[0], bs.inputs["Base Color"])
        if glow:
            link(tex.outputs[0], bs.inputs["Emission Color"])
    else:
        bs.inputs["Base Color"].default_value = color
        bs.inputs["Emission Color"].default_value = color
    bs.inputs["Emission Strength"].default_value = glow
    materials[id] = m


for entry in [
    ("sod", "946543", 0.29, 0, 0.9, "grass"),
    ("dirt", "866245", 0.29),
    ("grass", "80b737", 0.22),
    ("herb", "53892a", 0.19),
    ("rock", "8c8a83", 0.25),
    ("slate", "65686b", 0.21),
    ("sand", "e6d792", 0.12),
    ("snow", "deeaf6", 0.06),
    ("oak", "735131", 0.22, 0, 0.8, "bark"),
    ("pine", "4b3529", 0.23, 0, 0.86, "bark"),
    ("birch", "e3e1cf", 0.12, 0, 0.83, "birch"),
    ("leaf", "518c28", 0.32, 0, 0.89, "leaf"),
    ("fir", "296348", 0.28, 0, 0.87, "leaf"),
    ("lime", "84ab2f", 0.28, 0, 0.8, "leaf"),
    ("hedge", "315f22", 0.31, 0, 0.84, "leaf"),
    ("wood", "ba874e", 0.19, 0, 0.7, "plank"),
    ("roof", "874025", 0.16, 0, 0.86, "plank"),
    ("brick", "807979", 0.23, 0, 0.9, "stone"),
    ("dark", "3d281d", 0.25),
    ("iron", "4d5053"),
    ("red", "d6381e"),
    ("honey", "f4aa21"),
    ("pale", "f4e3bf", 0.09),
    ("flame", "ff8121", 0.17, 10),
    ("hot", "ffe891", 0.1, 16),
    (
        ("pane", "ffae39", 0.2, 3)
        if world == "valley"
        else ("pane", "ffac39", 0.3, 1.85)
    ),
    ("light", "fff5cc", 0.13, 2),
    ("water", "1b7a89", 0.015, 0.15, 0.105),
    ("fall", "60c4ce", 0.14, 0.28, 0.22),
    ("foam", "bfecff", 0.05, 0.48, 0.47),
    ("ice", "6acaec", 0.1, 0.4),
    ("buff", "ad6745", 0.12),
    ("hair", "42271e", 0.12),
    ("boot", "412d22"),
    ("steel", "839aaa"),
    ("rust", "cb4921"),
    ("teal", "187e92"),
    ("navy", "193949"),
    ("tan", "c9955a"),
    ("leather", "995627"),
    ("strap", "60371f"),
    ("wool", "a9c5be"),
    ("gold", "ffc35e", 0.19, 0.25),
    ("black", "231c2c", 0.19),
    ("ruby", "742633", 0.26),
    ("basalt", "3f3741", 0.21),
    ("lava", "ff5116", 0.4, 1.56, 0.4),
    ("shroom", "1d9798"),
    ("soul", "4ffbf9", 0.17, 4),
    ("endrock", "dcd491", 0.24),
    ("endwall", "9072a0", 0.18, 0, 0.8, "stone"),
    ("purpur", "b775bf"),
    ("violet", "b04bf7", 0.18, 3),
    ("pearl", "f9caff", 0.12, 2.4),
    ("blue", "577de5", 0.2, 1.5),
    ("cloud", "fff6e2", 0, 0.26),
    ("stars", "d4cfff", 0, 4),
]:
    material(*entry)


# Face batches for tiled cuboids.
def box(x, y, z, a=1, b=1, h=1, m="rock", top=None, angle=0):
    if h < 0.001:
        return
    if angle:
        c = cos(angle)
        d = sin(angle)
        cx = x + a / 2
        cy = y + b / 2
        xy = [
            (cx + i * c - j * d, cy + i * d + j * c)
            for i, j in [
                (-a / 2, -b / 2),
                (a / 2, -b / 2),
                (a / 2, b / 2),
                (-a / 2, b / 2),
            ]
        ]
    else:
        xy = [(x, y), (x + a, y), (x + a, y + b), (x, y + b)]
    vs, fs, uv = geo[m]
    i = len(vs)
    vs.extend([(X, Y, z) for X, Y in xy] + [(X, Y, z + h) for X, Y in xy])
    for j in range(4):
        k = (j + 1) % 4
        w = a if j % 2 == 0 else b
        fs.append((i + j, i + k, i + k + 4, i + j + 4))
        uv.extend([(0, 0), (w, 0), (w, h), (0, h)])
    fs.append((i + 3, i + 2, i + 1, i))
    uv.extend([(0, 0), (a, 0), (a, b), (0, b)])
    if top and top != m:
        vs, fs, uv = geo[top]
        i = len(vs) - 4
        vs.extend((X, Y, z + h) for X, Y in xy)
    fs.append((i + 4, i + 5, i + 6, i + 7))
    uv.extend([(0, 0), (a, 0), (a, b), (0, b)])


def cube(x, y, z, m):
    box(x, y, z, 1, 1, 1, m)


def pt(x, y, z, power, color, rad=0.5):
    l = bpy.data.lights.new("glow", "POINT")
    l.energy = power
    l.color = rgb(color)[:3]
    l.shadow_soft_size = rad
    o = bpy.data.objects.new("lamp", l)
    s.collection.objects.link(o)
    o.location = (x, y, z)


def flush():
    for key, (vs, fs, uv) in geo.items():
        mesh = bpy.data.meshes.new(key)
        mesh.from_pydata(vs, [], fs)
        mesh.materials.append(materials[key])
        lay = mesh.uv_layers.new()
        lay.data.foreach_set("uv", np.asarray(uv, dtype=np.float32).reshape(-1))
        mesh.update()
        obj = bpy.data.objects.new(key, mesh)
        s.collection.objects.link(obj)
    geo.clear()


def tree(x, y, z, kind="oak", scale=1):
    t = R.randint(5, 7) if kind != "pine" else R.randint(8, 12)
    log = "oak" if kind == "amber" else kind
    leaves = {"birch": "lime", "pine": "fir", "amber": "honey"}.get(
        kind, R.choice(["leaf", "hedge", "leaf"])
    )
    box(x, y, z, scale, scale, t * scale, log)
    rings = (
        [(t - 3, 2), (t - 2, 2), (t - 1, 1), (t, 1)]
        if kind != "pine"
        else [(t - j, max(1, 1 + j // 3) - (j + 1) % 2) for j in range(t - 3)]
    )
    for lv, r in rings:
        for i in range(-r, r + 1):
            cut = 1 if r and abs(i) == r and R.random() > 0.15 else 0
            box(
                x + i * scale,
                y + (-r + cut) * scale,
                z + lv * scale,
                scale,
                (2 * r + 1 - 2 * cut) * scale,
                scale,
                leaves,
            )


def plant(x, y, z, flower=None):
    height = R.choice([0.25, 0.375, 0.5])
    if flower:
        box(x, y, z, 0.063, 0.063, height, "herb")
        box(x - 0.094, y - 0.038, z + height, 0.25, 0.125, 0.125, flower)
        box(x - 0.031, y - 0.038, z + height + 0.125, 0.125, 0.125, 0.0625, flower)
    else:
        for j in range(5):
            box(
                x + R.uniform(-0.24, 0.24),
                y + R.uniform(-0.18, 0.18),
                z,
                0.065,
                0.063,
                height * R.choice([0.5, 1, 1.3]),
                R.choice(["herb", "lime", "grass"]),
            )


def lamp(x, y, z):
    box(x - 0.09, y - 0.09, z, 0.18, 0.18, 1, "pine")
    box(x - 0.17, y - 0.17, z + 1, 0.34, 0.34, 0.42, "flame")
    box(x - 0.12, y - 0.12, z + 1.32, 0.24, 0.24, 0.25, "hot")
    pt(x, y, z + 1.42, 30, "ffac41")


def player(x, y, z, theta, second):
    def body(a, b, c, w, d, h, mat):
        dx = (a + w / 2) / 8
        dy = (b + d / 2) / 8
        box(
            x + dx * cos(theta) - dy * sin(theta) - w / 16,
            y + dx * sin(theta) + dy * cos(theta) - d / 16,
            z + c / 8,
            w / 8,
            d / 8,
            h / 8,
            mat,
            angle=theta,
        )

    # Block avatar, 8x8 head, 8x12 torso, original pixel hiking outfits.
    primary = "teal" if second else "rust"
    shade = "navy" if second else "ruby"
    edge = "ice" if second else "honey"
    for i, side in enumerate([-1, 1]):
        a = -4 if i == 0 else 0.03
        b = -2 + side * (0.8 if second else -0.45)
        body(a, b, 0, 3.98, 4, 12, "navy")
        body(a - 0.1, b - 0.1, 0, 4.2, 4.2, 4, "boot")
        body(a - 0.1, b - 0.1, 3, 4.2, 4.2, 0.9, "leather")
        body(a + 0.25, b - 0.15, 1, 1.8, 0.2, 0.9, "strap")
        a = -8 if i == 0 else 4
        b = -2 + (side * 0.35)
        body(a, b, 12, 4, 4, 12, primary)
        body(a - 0.04, b - 0.04, 12, 4.08, 4.08, 3, "buff")
        body(a - 0.1, b - 0.1, 15, 4.2, 4.2, 2, shade)
        body(a - 0.1, b - 0.1, 20, 4.2, 4.2, 1, edge)
        body(a + 0.12, b - 0.1, 17, 1.85, 0.13, 1, shade)
    body(-4, -2, 12, 8, 4, 12, primary)
    body(-4.1, -2.14, 12, 8.2, 4.28, 1.1, "strap")
    body(-4.3, -2.25, 22, 8.6, 4.5, 2.1, edge)
    body(-4, -4, 24, 8, 8, 8, "buff")
    if second:
        body(-4.05, -4.05, 27, 8.1, 7.6, 5.1, "hair")
        body(-4, -4.1, 25, 8, 1, 5, "hair")
        for j in range(8):
            body(
                j - 4,
                -4.15,
                25 + (j % 3),
                1,
                0.25,
                R.choice([2, 4, 5, 6]),
                R.choice(["hair", "dark", "strap"]),
            )
        body(-4.15, -3.95, 29.8, 8.3, 8.1, 1.25, "dark")
    else:
        body(-4.18, -4.2, 24, 8.36, 8.4, 8.25, primary)
        body(-4.24, -4.28, 24, 8.48, 8.54, 1.1, shade)
        body(-4.25, -4.3, 30.5, 8.5, 8.54, 1.4, "leather")
        body(-4.27, -4.35, 27.25, 8.54, 8.68, 0.78, "honey")
        body(-3.3, 3.9, 24.5, 6.6, 0.4, 5.8, "buff")
    for i in [-1, 1]:
        body(i * 3 - 1, -2.3, 13, 1.9, 4.65, 11.25, "leather")
    body(-3.8, -5, 13, 7.6, 3, 8.7, "strap")
    body(-3.42, -5.12, 13.4, 6.84, 3.15, 7.6, "leather")
    body(-3.8, -5.3, 18.3, 7.6, 3.2, 2, "tan")
    body(-2.2, -5.6, 14, 4.4, 0.8, 2.8, "strap")
    body(-0.75, -5.74, 17.4, 1.5, 0.4, 2.15, "gold")
    body(-4.4, -5.14, 20.7, 8.8, 3.25, 2.7, "wool" if not second else "tan")
    for a in [-3.35, 2.32]:
        body(a, -5.29, 20.6, 1.1, 3.5, 3, "strap")
    if second:
        body(-6.5, -1, 7, 1, 1, 6, "dark")
        body(-7.6, -2, 6, 3.25, 3, 1, "iron")
        body(-7.35, -1.7, 7, 2.7, 2.55, 3.5, "pane")
        for a in [-7.4, -5]:
            body(a, -1.8, 7, 0.35, 0.3, 3.5, "iron")
        body(-7.6, -2, 10.5, 3.25, 3, 1, "iron")
        pt(x - 0.68, y - 0.58, z + 1.05, 15, "ff9829")


def ridge():
    for x in range(-19, 19):
        for y in range(-5, 17):
            border = floor(1.7 + abs(x) * 1.04 + sin(x * 1.35) * 0.91)
            if y > border:
                continue
            v = floor(
                max(0, (abs(x) - 6) * 0.49) + max(0, (y - 6) * 0.31) + 0.17 * R.random()
            )
            if abs(x) < 3:
                v = -1 if y >= 1 else 0
            box(x, y, -14, 1, 1, 13 + v, "dirt")
            box(x, y, v - 1, 1, 1, 1, "sod", "grass")
            if (abs(x) > 3 or y < 1) and y >= -3:
                for _ in range(R.randint(0, 4)):
                    plant(
                        x + R.random(),
                        y + R.random(),
                        v,
                        R.choice(["pale", "red", "honey"])
                        if R.random() < 0.19
                        else None,
                    )
    for x, y, z, t in [
        (-8, 1, 1, "oak"),
        (-11, 6, 3, "birch"),
        (-10, 8, 3, "oak"),
        (9, 4, 2, "oak"),
        (10, 6, 2, "birch"),
        (10, 3, 2, "oak"),
        (11, 7, 2, "birch"),
        (-11, 10, 2, "oak"),
    ]:
        tree(x, y, z, t)
    a, y, y2 = (
        (2.39, 0.24, 0.29)
        if phone
        else (4.3, 1.64, 1.69)
        if tablet
        else (5.41, 1.82, 1.89)
    )
    player(-a, y, 0.02, -0.41, False)
    player(a, y2, 0.02, 0.41, True)
    pt(-3.6, 3, 4, 455, "ffbc66", 1.8)
    pt(3.5, 3.8, 4, 615, "ffb453", 1.8)
    pt(0, -6, 9, 465, "fff9da", 5)


def hut(x, y, z, size=1, wind=False):
    def b(a, t, h, w, d, v, m):
        box(x + a * size, y + t * size, z + h * size, w * size, d * size, v * size, m)

    H = 10 if wind else 5
    b(-3, 0, 0, 7, 6, 2, "brick")
    b(-3, 0, 2, 7, 6, H - 2, "pale" if wind else "wood")
    for i in [-3, 0, 3]:
        b(i, -0.18, 0.2, 0.9, 6.5, H, "oak")
    for u in range(0, H, 4):
        b(-3.2, -0.25, u, 7.4, 6.6, 0.86, "pine")
        for i in [-2, 1]:
            b(i, -0.14, u + 1, 2, 6.28, 2, "pane")
            b(i + 0.87, -0.23, u + 1, 0.25, 6.4, 2, "oak")
    for j in range(5):
        b(-4 + j, -1, H + j, 9 - 2 * j, 8, 1, "oak")
        b(-4 + j, -1.11, H + j, 1, 8.2, 1.22, "roof")
        b(4 - j, -1.11, H + j, 1, 8.2, 1.22, "roof")
    b(-2, 3, H, 1, 1, 5, "brick")
    if wind:
        b(-0.25, -2, H - 0.5, 1.5, 2, 1.5, "dark")
        for i in range(4):
            a = pi * 0.18 + i * pi * 0.5
            for j in range(1, 8):
                dx = round(sin(a) * j)
                dz = round(cos(a) * j)
                b(dx, -2.1, H + dz, 0.87, 0.7, 1.05, "oak")
                if j > 1:
                    b(dx + 0.97 * cos(a), -2, H + dz - sin(a), 1.54, 0.46, 1.52, "pale")


def meadow():
    ridge()
    # Broad valley. The river meanders from the mountains to the viewer.
    box(-195, 1, -9.6, 390, 230, 0.38, "water")

    def terrain(x, y):
        water = 5 * sin(y / 12 - 1.6) + 6 * sin(y / 25)
        dist = abs(x - water) - 4 - y * 0.064
        if dist <= 0:
            return -11
        a = 1 + int(min(8, dist) * 0.51) + floor(max(0, dist - 8) * 0.21)
        return int(
            -10
            + a
            + min(1, dist * 0.15)
            * (
                2 * sin(y * 0.18 + x * 0.12)
                + 1.62 * sin(x * 0.28 + y * 0.092)
                + 1.2 * sin(x * 0.34 - y * 0.15)
            )
        )

    for y in range(3, 104):
        for x in range(-int(y * 0.91) - 10, int(y * 0.91) + 10):
            v = terrain(x, y)
            if v < -9:
                continue
            rock = v > 1 and R.random() < 0.23
            box(x, y, -15, 1, 1, v + 14, "rock" if v > 1 else "dirt")
            box(
                x,
                y,
                v - 1,
                1,
                1,
                1,
                "rock" if rock else "sod" if v > -9 else "sand",
                "rock" if rock else "grass" if v > -9 else "sand",
            )
            if (
                v > -8
                and R.random() < 0.067
                and y > 17
                and (x < min(-8, -y * 0.32) or x > max(16, y * 0.53) or y > 65)
            ):
                tree(
                    x,
                    y,
                    v,
                    R.choice(["oak", "pine", "birch", "pine"] if y < 65 else ["pine"]),
                )
            elif R.random() < 0.16 and y < 32:
                plant(
                    x + 0.5, y + 0.5, v, R.choice(["red", "honey", "pale", None, None])
                )
    for i, (x, y) in enumerate(
        [
            (20, 46),
            (29, 50),
            (20, 57),
            (-20, 53),
            (-27, 62),
            (-16, 47),
            (33, 68),
            (-7, 79),
            (-15, 82),
        ]
    ):
        v = terrain(x, y) + (5 if i == 0 else 0)
        box(x - 4, y, v - 8, 9, 7, 8, "brick")
        hut(x, y, v, 1 if i != 0 else 1.15, i == 0)
    for y in [24, 59]:
        for x in range(-8, 19):
            v = -7 + int(1.3 * cos((x - 3) * 0.125))
            box(x, y, v, 1, 3, 0.58, "wood")
            if x % 4 == 0:
                box(x, y, -10, 0.6, 3, v + 11.5, "oak")
                if not x % 8:
                    lamp(x + 0.25, y + 0.28, v + 1.5)
            for yy in [y, y + 2.7]:
                box(x, yy, v + 1, 1, 0.28, 0.32, "oak")
    for i in range(260):
        x = R.uniform(-25, 25)
        y = R.uniform(4, 90)
        box(
            x,
            y,
            -9.21,
            R.uniform(0.3, 1.7),
            0.125,
            0.03,
            R.choice(["fall", "water", "foam" if i % 7 == 0 else "water"]),
        )
    for x, y, h, r in [
        (-57, 94, 46, 49),
        (67, 106, 42, 45),
        (-15, 168, 41, 60),
        (34, 192, 42, 58),
        (-116, 181, 70, 89),
        (106, 205, 70, 75),
        (-13, 131, 18, 32),
    ]:
        for i in range(-r, r, 2):
            for j in range(-r, r, 2):
                dist = sqrt(i * i + j * j) / r
                v = round(
                    (1 - dist) * h
                    + 2.26 * sin(i * 0.36 + j * 0.07)
                    + 1.8 * sin(j * 0.58 - i * 0.3)
                    + 1.6 * sin(i * 0.57 + j * 0.69)
                )
                if v < -9:
                    continue
                rock = "rock" if v > 11 else "fir" if v < 6 else "hedge"
                if v > h * 0.59 + R.uniform(-2, 2) and h > 28:
                    rock = "snow"
                box(x + i, y + j, -12, 2, 2, v + 12, rock)


def floating(x, y, z, r, stone, top, face=""):
    for i in range(-r, r + 1):
        for j in range(-r, r + 1):
            d = sqrt(i * i + j * j)
            if d + R.uniform(-0.95, 0.95) > r:
                continue
            depth = 1 + int((r - d + 1) * 1.22 + sin(j * 0.8) + R.uniform(0.5, 2))
            box(x + i, y + j, z - depth, 1, 1, depth, stone)
            if face:
                box(x + i, y + j, z - 1, 1, 1, 1, face, top)
            elif top != stone:
                cube(x + i, y + j, z - 1, top)
            if face and R.random() < 0.19:
                plant(
                    x + i + 0.5,
                    y + j + 0.5,
                    z,
                    R.choice([None, "pale", "honey", "ice"]),
                )


def heavens():
    for x, y, z, r in [
        (0, -5, 0, 9),
        (-10, 6, -3, 6),
        (15, 14, 2, 9),
        (0, 36, 0, 11),
        (-24, 43, 9, 10),
        (33, 68, 6, 12),
        (-6, 77, 16, 8),
        (20, 105, 22, 14),
        (-68, 99, 15, 20),
    ]:
        floating(x, y, z, r, "rock", "lime", "sod")
        if y > 5:
            for _ in range(3):
                i = R.randint(-r // 2, r // 2)
                j = R.randint(-1, r // 2)
                if abs(x + i) > 4:
                    tree(x + i, y + j, z, R.choice(["amber", "birch", "amber"]))
            if y != 36:
                for j in range(R.randint(1, 3)):
                    box(x - r // 2 + j, y - r + 1, -53, 1, 1, z + 53, "fall")
                    box(
                        x - r // 2 + j,
                        y - r + 0.945,
                        z - R.randint(4, 51),
                        0.32,
                        0.1,
                        3,
                        "foam",
                    )
        if y == 36:
            for xx in [-6, -3, 3, 6]:
                for yy in [-1, 6]:
                    box(x + xx, y + yy, z, 1.3, 1.3, 8, "pale")
                    for h in [0, 6.7]:
                        box(x + xx - 0.4, y + yy - 0.4, z + h, 2, 2, 1.2, "honey")
            for k in range(5):
                box(
                    -8 + 2 * k,
                    y - 2 + k * 0.26,
                    z + 8 + k,
                    17 - 4 * k,
                    10 - k * 0.52,
                    1,
                    "pale" if k % 2 == 0 else "honey",
                )
            box(0, y + 0.6, z, 1, 1, 5, "ice")
    for i in range(64):
        x = R.randint(-150, 150)
        y = R.randint(76, 220)
        z = R.randint(-55, 52)
        floating(x, y, z, R.randint(3, 10), "rock", "grass", "sod")
    for i in range(80):
        x = R.randint(-95, 95)
        y = R.randint(10, 180)
        box(x, y, -R.randint(30, 54), 18, 12, 2, "cloud")
    box(-7, 1, 0, 1, 1, 5, "pane")
    box(-3, 1, 0, 1, 1, 5, "pane")
    box(-6, 1, 4, 3, 1, 1, "pane")
    box(-6, 1, 0, 3, 1, 1, "pane")
    box(-6, 1.4, 1, 3, 0.18, 3, "blue")
    for i in range(36):
        y = 5 + i
        if i % 4 == 0:
            box(0, y, -0.55, 2, 1, 0.65, "pale")


def nether():
    box(-130, 0, -12, 260, 165, 1, "lava")
    for i in range(1250):
        x = R.randint(-40, 40)
        y = R.randint(0, 74)
        box(x, y, -11, R.random() * 3, 0.23, 0.09, "flame" if i % 3 == 0 else "ruby")
    for sign in [-1, 1]:
        for y in range(122):
            side = 10 + y * 0.21 + 3 * sin(y * 0.17 + sign)
            for i in range(13):
                x = sign * (int(side) + i)
                h = int(2 * sin(x / 2) + 3 * sin(y / 4) + i * 2.7 + 4 * sin(y * 0.08))
                box(
                    x,
                    y,
                    -13,
                    1,
                    1,
                    13 + h,
                    "basalt" if i < 4 and R.random() < 0.79 else "ruby",
                )
                if R.random() < 0.014:
                    cube(x, y, h, "flame")
                if i == 1 and R.random() < 0.19:
                    box(x, y, h, 1, 1, 4, "dark")
                    box(x - 1, y - 1, h + 3, 3, 3, 2, "shroom" if sign == 1 else "red")
                if i == 2 and y > 29 and R.random() < 0.026:
                    box(x - 3 * sign, y, -11, 2, 1, 62, "lava")
    for i in range(220):
        x = R.randint(-87, 85)
        y = R.randint(1, 123)
        h = R.randint(2, 26)
        w = R.randint(3, 13)
        box(x, y, 39 - h, w, w, h + 1, "ruby" if i % 3 else "basalt")
        if i % 4 == 1:
            box(x, y, 38 - h, 3, 2, 1, "pane")
    for i in range(26):
        x = R.randint(-75, 76)
        y = R.randint(54, 130)
        if abs(x) < 13:
            continue
        box(x, y, -11, R.randint(4, 8), 4, 56, "basalt")
        if i % 2 == 1:
            box(x - 1, y, -11, 1, 2, 51, "lava")
    for i in range(-34, 35):
        box(i, 32, -2, 1, 8, 2, "black")
        if i % 9 < 3:
            box(i, 32, -11, 1, 8, 10, "black")
        if i % 9 < 5:
            box(i - 1, 32, -5, 1, 8, 4, "black")
        if i % 4 == 0:
            box(i, 32, 0, 1, 1, 2, "black")
            cube(i, 32, 2, "soul")
    pt(1, 12, 8, 3550, "ff8445", 6)
    pt(3, -1, 4, 1250, "ff7532", 3)
    for x in [-12, 11]:
        box(x, 30, -11, 7, 10, 19, "black")
        for i in range(4):
            box(x + i * 2, 29.8, 5, 0.9, 1, 2, "flame")
        for i in range(4):
            box(x - 1 + i * 3, 29, 8, 1, 12, 2, "black")
        box(x - 1, 29, 8, 9, 11, 1, "black")
        box(x - 1, 29, 4, 9, 11, 1, "ruby")
    floating(0, -6, 0, 9, "basalt", "ruby")
    box(-6, 1, -11, 1, 1, 41, "lava")
    box(-5, 1, -11, 1, 1, 41, "lava")
    for i in range(18):
        cube(
            R.randint(-24, 24),
            R.randint(6, 70),
            R.randint(-8, 25),
            R.choice(["flame", "ruby", "basalt"]),
        )


def end():
    for i in range(1000):
        u = R.uniform(-193, 193)
        h = R.uniform(-80, 115)
        r = R.uniform(0.21, 1)
        box(u, 231, h, r, 0.12, r, "stars")
    for x, y, z, r in [
        (0, -5, 0, 9),
        (13, 15, -2, 9),
        (-15, 28, -6, 10),
        (-1, 46, -7, 14),
        (-35, 62, -4, 18),
        (26, 88, 7, 27),
        (-67, 109, 3, 23),
    ]:
        floating(x, y, z, r, "endrock", "endrock")
        for i in range(10):
            u = x + R.randint(-r // 2, r // 2)
            v = y + R.randint(-r // 2, r // 2)
            h = R.randrange(2, 8)
            if y < 0 or (y > 0 and abs(u) < 3):
                continue
            box(u, v, z, 0.58, 0.58, h, "black")
            for direction in [-1, 1]:
                w = z + h - R.randint(0, 2)
                box(u + min(direction, 0), v, w, 1.55, 0.61, 0.62, "black")
                box(u + direction, v, w, 0.59, 0.63, 2, "black")
                cube(u + direction - 0.2, v - 0.17, w + 2, "purpur")
        if y > 0:
            for i in range(2 if y < 40 else 3):
                a = x + 5 * (i - 1)
                b = y + i * 3
                v = z + R.randint(5, 11)
                box(a, b, z, 3, 3, v - z, "endwall")
                box(a - 1, b - 1, v, 5, 5, 4, "purpur")
                for j in range(2):
                    box(a - 0.35 + j * 2.5, b - 1.09, v + 0.5, 0.8, 0.2, 2.1, "pearl")
                for j in range(3):
                    box(
                        a - 2 + j,
                        b - 2 + j,
                        v + 4 + j,
                        7 - j * 2,
                        7 - j * 2,
                        1,
                        "shroom" if j != 1 else "fir",
                    )
                box(a + 1.4, b + 1.4, v + 7, 0.2, 0.2, 3, "pearl")
                for j in [0, 2]:
                    box(a + j, b - 0.1, z, 0.16, 0.1, v - z, "violet")
                pt(a, b - 2, v, 132, "ef5dff")
            box(x - 4, y + 2, z + 5, 10, 4, 1, "endwall")
    for i in range(26):
        x = R.randint(-120, 122)
        y = R.randint(78, 180)
        floating(x, y, R.randint(-35, 20), R.randint(4, 14), "endrock", "endrock")
    pt(3, 4, 1, 146, "bc70ff")


def rays():
    bpy.ops.mesh.primitive_cube_add(size=2, location=(0, 22, 10))
    obj = bpy.context.object
    obj.scale = (44, 36, 23)
    mat = bpy.data.materials.new("air")
    mat.use_nodes = True
    n = mat.node_tree.nodes
    mat.node_tree.nodes.remove(n.get("Principled BSDF"))
    sh = n.new("ShaderNodeVolumeScatter")
    sh.inputs["Density"].default_value = 0.0038
    sh.inputs["Anisotropy"].default_value = 0.72
    sh.inputs["Color"].default_value = (1, 0.86, 0.54, 1)
    mat.node_tree.links.new(sh.outputs[0], n.get("Material Output").inputs[1])
    obj.data.materials.append(mat)


def environment(bg, up, suncolor, strength, skyglow, loc):
    # Directional sun and a camera sky with square sun.
    d = Vector(loc).normalized()
    sun = bpy.data.lights.new("day", "SUN")
    sun.energy = strength
    sun.color = rgb(suncolor)[:3]
    sun.angle = 0.026
    so = bpy.data.objects.new("sun", sun)
    s.collection.objects.link(so)
    so.rotation_euler = (-d).to_track_quat("-Z", "Y").to_euler()
    sky = bpy.data.worlds.new("sky")
    s.world = sky
    sky.use_nodes = True
    n = sky.node_tree.nodes
    link = sky.node_tree.links.new
    background = n.get("Background")
    background.inputs[1].default_value = skyglow
    tc = n.new("ShaderNodeTexCoord")
    sep = n.new("ShaderNodeSeparateXYZ")
    link(tc.outputs["Normal"], sep.inputs[0])
    inv = n.new("ShaderNodeMath")
    inv.operation = "MULTIPLY"
    inv.inputs[1].default_value = -3.3
    link(sep.outputs[2], inv.inputs[0])
    ramp = n.new("ShaderNodeValToRGB")
    ramp.color_ramp.elements[0].color = rgb(bg)
    ramp.color_ramp.elements[1].color = rgb(up)
    link(inv.outputs[0], ramp.inputs[0])
    link(ramp.outputs[0], background.inputs[0])
    if world in ("valley", "sky"):
        x, y, z = loc
        box(
            x * 450 - 18,
            450,
            z * 450 - 15,
            36,
            1,
            36,
            "hot" if world == "valley" else "light",
        )
        for i in range(90):
            x = R.randint(-270, 280)
            y = R.randint(95, 390)
            z = R.choice([32, 43, 59])
            if abs(x / y - loc[0]) < 0.21 and abs(z / y - loc[2]) < 0.14:
                continue
            for j in range(R.randint(1, 4)):
                box(
                    x + R.randint(-12, 10),
                    y + R.randint(-9, 9),
                    z,
                    R.randint(7, 28),
                    R.randint(8, 21),
                    2.65,
                    "cloud",
                )
    # Gradual aerial perspective, using ray distance.
    for m in materials.values():
        n = m.node_tree.nodes
        link = m.node_tree.links.new
        info = n.new("ShaderNodeCameraData")
        t = n.new("ShaderNodeMapRange")
        link(info.outputs["View Distance"], t.inputs[0])
        t.inputs[1].default_value = 11
        t.inputs[2].default_value = 286 if world != "nether" else 133
        t.inputs[4].default_value = 0.68
        mix = n.new("ShaderNodeMixShader")
        em = n.new("ShaderNodeEmission")
        em.inputs[0].default_value = rgb(bg)
        em.inputs[1].default_value = skyglow * 0.64
        link(t.outputs[0], mix.inputs[0])
        link(n.get("Principled BSDF").outputs[0], mix.inputs[1])
        link(em.outputs[0], mix.inputs[2])
        link(mix.outputs[0], n.get("Material Output").inputs[0])


camera = bpy.data.cameras.new("lens")
cam = bpy.data.objects.new("camera", camera)
s.collection.objects.link(cam)
s.camera = cam
camera.clip_end = 1600
if phone:
    camera.sensor_fit = "VERTICAL"
    camera.angle_y = math.radians(86)
else:
    camera.angle = math.radians(71 if tablet else 80)
cam.location = (
    (0, -9.6, 6.63) if phone else (0, -7.2, 5.48) if tablet else (0, -9, 4.94)
)
cam.rotation_euler = (
    Vector((0.0, 1, -0.014 if phone else -0.045 if tablet else -0.076))
    .to_track_quat("-Z", "Y")
    .to_euler()
)
if world == "valley":
    meadow()
    rays()
    environment(
        "ffd391",
        "1890db",
        "ffcf85",
        12,
        1.16,
        (-0.195, 1, 0.504)
        if phone
        else (-0.286, 1, 0.314)
        if tablet
        else (-0.286, 1, 0.241),
    )
if world == "sky":
    heavens()
    environment("fbe4bc", "3d8cff", "fff2ce", 4.4, 1.18, (0.24, 1, 0.19))
if world == "nether":
    nether()
    environment("e74a28", "482034", "fd6a32", 1.8, 0.51, (0.52, 1, 0.21))
if world == "end":
    end()
    environment("9c65e5", "21124c", "fdadff", 3, 0.46, (-0.7, 1, 0.48))
flush()
s.use_nodes = True
n = s.node_tree.nodes
n.clear()
link = s.node_tree.links.new
layers = n.new("CompositorNodeRLayers")
g = n.new("CompositorNodeGlare")
g.glare_type = "FOG_GLOW"
g.quality = "HIGH"
g.inputs["Threshold"].default_value = 1.6
g.inputs["Size"].default_value = 0.78
g.inputs["Strength"].default_value = 1.1
link(layers.outputs["Image"], g.inputs["Image"])
link(g.outputs["Image"], n.new("CompositorNodeComposite").inputs[0])
print("Begin render", world, W, flush=True)
bpy.ops.render.render(write_still=True)
print("SUCCESS", world, W, flush=True)
