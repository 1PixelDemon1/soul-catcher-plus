# SPDX-License-Identifier: MIT
"""Bake the editable Soul Wyrm geometry into the Forge client model."""
import json
from pathlib import Path
from model_surfaces import bake, java_geometry

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'modeling/soul-wyrm/soul_wyrm.bbmodel'
OUTPUT = ROOT / 'src/main/java/dev/soulcatcherplus/client/model'


def main():
    model = json.loads(SOURCE.read_text(encoding='utf-8'))
    animated = {group['name'] for group in model['groups']}
    ordered, surfaces, report = bake(model, animated, lambda texture, poly: (Path(texture['name']).stem.upper(), poly))
    (OUTPUT / 'SoulWyrmGeometry.java').write_text(java_geometry('SoulWyrmGeometry', 'CuboidModelPart<Material>',
        'dev.soulcatcherplus.client.model.SoulShamanModel.Material', ordered, surfaces), encoding='utf-8')
    roots = [group['origin'][2] for group, parent, _ in ordered if parent is None]
    spacing = ', '.join(f'{right-left:.4f}'.rstrip('0').rstrip('.') for left, right in zip(roots, roots[1:]))
    layout = (
        '// SPDX-License-Identifier: MIT\n'
        '// Generated from the root pivots by scripts/export_soul_wyrm.py.\n'
        'package dev.soulcatcherplus.entity;\n\n'
        'final class SoulWyrmLayout {\n'
        f'    static final double[] LINKS = {{{spacing}}};\n'
        '    private SoulWyrmLayout() {}\n'
        '}\n'
    )
    (OUTPUT.parent.parent / 'entity/SoulWyrmLayout.java').write_text(layout, encoding='utf-8')
    print('Soul Wyrm:', report)


if __name__ == '__main__':
    main()
