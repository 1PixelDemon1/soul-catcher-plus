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
elements = []
for cube in plan['cubes']:
    if cube['name'] in plan['groups'][-1]['children']:
        continue
    faces = {}
    for direction, face in cube['faces'].items():
        tex = plan['textures'][face['texture']]
        name = tex['name']
        if name not in materials:
            shutil.copyfile(root / tex['path'], folder / (name + '.png'))
            materials[name] = 'soulcatcherplus:block/soul_flask/' + name
        uv = [round(v * 16 / tex['width'], 4) for v in face['uv']]
        faces[direction] = dict(texture='#' + name, uv=uv)
    elements.append({'from': game_coords(cube['from']), 'to': game_coords(cube['to']), 'faces': faces})

models = assets / 'models/block'
save(models / 'soul_flask.json', dict(parent='minecraft:block/block', render_type='minecraft:translucent',
                                     textures=materials, elements=elements))
faces = {side: dict(texture='#souls', uv=[0, 2.4, 16, 13.6]) for side in ('north','south','east','west')}
faces['up'] = dict(texture='#souls', uv=[0,0,16,16])
save(models / 'soul_flask_contents.json', dict(render_type='minecraft:translucent',
     textures=dict(souls='soulcatcherplus:block/soul_flask/vortex', particle='#souls'),
     elements=[{'from':[2.98,0,2.98], 'to':[13.02,7,13.02], 'faces':faces}]))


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
