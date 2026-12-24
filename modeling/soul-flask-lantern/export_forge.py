"""Export the flask study to the Forge 1.20.1 resource tree passed on the command line."""
import json
import math
import shutil
import struct
import sys
import zlib
from pathlib import Path

root = Path(__file__).resolve().parent
assets = Path(sys.argv[1]) / 'assets/soulcatcherplus'
plan = json.loads((root / 'plan.json').read_text())
folder = assets / 'textures/block/soul_flask'
folder.mkdir(parents=True, exist_ok=True)


def save(path, data):
    path.write_text(json.dumps(data, indent=2) + '\n')


def game_coords(coords):
    return [round(x + offset, 4) for x, offset in zip(coords, (8, 0, 8))]


materials = dict(stone='minecraft:block/polished_blackstone', gold='minecraft:block/gold_block',
                 particle='#stone')
groups = {g['name']:g['children'] for g in plan['groups']}
shell, glass, liquid, indicator = [], [], [], []
for cube in plan['cubes']:
    name = cube['name']
    if name in groups['Lit'] and name != 'charge_0':
        continue
    faces = {}
    for direction, face in cube['faces'].items():
        tex = plan['textures'][face['texture']]
        mat = tex['name']
        if mat == 'soul_vortex':
            materials[mat] = 'soulcatcherplus:block/soul_flask/vortex'
        if mat not in materials:
            shutil.copyfile(root / tex['path'], folder / (mat + '.png'))
            materials[mat] = 'soulcatcherplus:block/soul_flask/' + mat
        uv = [round(v * 16 / tex['width'], 4) for v in face['uv']]
        faces[direction] = dict(texture='#' + mat, uv=uv)
    part = {'from': game_coords(cube['from']), 'to': game_coords(cube['to']), 'faces': faces}
    if name == 'charge_0':
        for key in ('from','to'):
            part[key][1] -= cube['from'][1]
        indicator.append(part)
    elif name in groups['Liquid']:
        # The renderer anchors this full-height mesh above the base and crops the side UVs from the bottom.
        part['from'][1], part['to'][1] = 0, 8.95
        del faces['down']
        for side in ('north','south','west','east'):
            faces[side]['uv'] = [0,0,16,13.8]
        liquid.append(part)
    elif name == 'glass' or name.startswith(('glint_', 'inset_')):
        if name == 'glass':
            del faces['up'], faces['down']
        glass.append(part)
    else:
        shell.append(part)


def layer(elements, render_type='minecraft:translucent'):
    used = {face['texture'][1:] for part in elements for face in part['faces'].values()}
    textures = {key:value for key,value in materials.items() if key in used}
    textures['particle'] = materials['stone']
    return dict(render_type=render_type, textures=textures, elements=elements)


models = assets / 'models/block'
save(models / 'soul_flask.json', dict(parent='minecraft:block/block', loader='forge:composite',
     textures=dict(particle=materials['stone']),
     children=dict(frame=layer(shell, 'minecraft:solid'), glass=layer(glass))))
save(models / 'soul_flask_contents.json', layer(liquid))
save(models / 'soul_flask_indicator.json', layer(indicator))


# A full phase shift advances the two spiral arms by half a revolution.
palette = [(9,65,112,96), (10,109,155,111), (12,158,183,126),
           (27,199,204,141), (83,232,224,163), (173,255,248,184)]
size, frames = 32, 32


def pixel(x, y, phase):
    u, v = ((i + .5) * 24 / size - 12 for i in (x,y))
    angle = math.atan2(v,u)
    wave = math.sin(math.hypot(u,v)*1.25 - 2*angle + .65*math.sin(v*.8) + phase)
    eddy = math.cos(.8*u + math.sin(.9*v) + angle - phase)
    level = round(2.4 + 1.45*wave + .8*eddy + .35*math.sin(x*63+y*21))
    return bytes(palette[max(0,min(5,level))])


def chunk(tag, data):
    return struct.pack('>I',len(data)) + tag + data + struct.pack('>I',zlib.crc32(tag+data))


rows = b''.join(b'\0' + b''.join(pixel(x,y,math.tau*f/frames) for x in range(size))
                for f in range(frames) for y in range(size))
header = struct.pack('>IIBBBBB',size,size*frames,8,6,0,0,0)
(folder/'vortex.png').write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR',header)
                                 + chunk(b'IDAT',zlib.compress(rows)) + chunk(b'IEND',b''))
save(folder/'vortex.png.mcmeta', dict(animation=dict(frametime=2, interpolate=True)))
