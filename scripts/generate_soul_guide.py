# SPDX-License-Identifier: MIT
"""Author the optional Patchouli guide and its two localizations.

Edit this catalog, then regenerate. Recipe pages reference real recipe IDs.
"""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / 'src/main/resources'
MINECRAFT = re.search(r'^minecraft_version=(.+)$', (ROOT / 'gradle.properties').read_text(), re.M).group(1).strip()
LEGACY_BOOK = MINECRAFT == '1.16.5'
BOOK_META = RES / 'data/soulcatcherplus/patchouli_books/soul_guide'
BOOK = BOOK_META if LEGACY_BOOK else RES / 'assets/soulcatcherplus/patchouli_books/soul_guide'
LANG = RES / 'assets/soulcatcherplus/lang'
translations = {'en_us': {}, 'ru_ru': {}}
FONT_ADVANCES = json.loads((Path(__file__).with_name('soul_guide_font.json')).read_text(encoding='utf-8'))['advances']
# Patchouli 53.3: 116 px pages, 156 px height, first-page text begins at 22 px.
# Leave room for the title, footer and small differences in key labels/resource packs.
TEXT_WIDTH = 110
MAX_TEXT_LINES = 12


def visible_text(text):
    def markup(match):
        command = match.group(1)
        if command.startswith('k:'):
            return 'Right Shift'  # Reserve more space than the default O/R key labels.
        return {'br2': '\n\n', 'br': '\n'}.get(command, '')
    return re.sub(r'\$\(([^)]*)\)', markup, text).replace('%%', '%')


def text_lines(text):
    lines = 0
    for paragraph in visible_text(text).split('\n'):
        used = 0
        lines += 1
        for word in paragraph.split():
            width = sum(FONT_ADVANCES.get(char, 8) for char in word)
            if width > TEXT_WIDTH:
                raise ValueError(f'Word exceeds the guide page width: {word}')
            if used and used + 4 + width > TEXT_WIDTH:
                lines += 1
                used = width
            else:
                used += (4 if used else 0) + width
    return lines


def paginate(text):
    chunks = []
    for paragraph in text.split('$(br2)'):
        chunk = ''
        for word in paragraph.split():
            candidate = (chunk + ' ' + word).strip()
            if chunk and text_lines(candidate) > MAX_TEXT_LINES:
                chunks.append(chunk)
                chunk = word
            else:
                chunk = candidate
        if chunk:
            chunks.append(chunk)
    pages = []
    current = ''
    for chunk in chunks:
        candidate = current + '$(br2)' + chunk if current else chunk
        if current and text_lines(candidate) > MAX_TEXT_LINES:
            pages.append(current)
            current = chunk
        else:
            current = candidate
    if current:
        pages.append(current)
    return pages


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8', newline='\n')


def tr(key, en, ru):
    key = 'guide.soulcatcherplus.' + key
    # Patchouli passes i18n text through String.format, even without arguments.
    translations['en_us'][key] = en.replace('%', '%%')
    translations['ru_ru'][key] = ru.replace('%', '%%')
    return key


def category(path, name, description, icon, order):
    data = {'name': tr(f'{path}.name', *name), 'description': tr(f'{path}.description', *description),
            'icon': icon, 'sortnum': order}
    for locale in translations:
        write(BOOK / f'{locale}/categories/{path}.json', data)


def crafting(*recipes, smithing=False):
    if not 1 <= len(recipes) <= 2:
        raise ValueError('A recipe page must contain one or two recipes')
    return {'type': 'smithing' if smithing else 'crafting',
            **{('recipe' if i == 0 else 'recipe2'): 'soulcatcherplus:' + r for i, r in enumerate(recipes)}}


def pylon_diagram(key, layers, title, caption):
    # Patchouli reads layers from the top. The pylon is the placement origin.
    # Patchouli scales to the footprint diagonal before tilting the preview.
    # Wildcards leave space for rotation without requiring empty blocks in the world.
    width = 3 if len(layers) == 3 else 1
    margin = '_' * width
    pattern = [[margin, layer.center(width, '_'), margin] for layer in layers]
    prefix = 'equipment.cages.' + key
    return {'type': 'multiblock', 'name': tr(prefix + '.name', *title),
            'text': tr(prefix + '.text', *caption),
            'multiblock': {'pattern': pattern,
                           'mapping': {'0': 'soulcatcherplus:soul_pylon',
                                       'F': 'soulcatcherplus:soul_flask'}}}


def pylon_diagrams():
    return [
        pylon_diagram('above', 'F0', ('Flask above', 'Колба сверху'),
                      ('The flask covers the cost the cage cannot pay.',
                       'Колба даёт недостающие души для призыва.')),
        pylon_diagram('below', '0F', ('Flask below', 'Колба снизу'),
                      ('When the cage fills, extra souls flow into the flask.',
                       'Когда клетка полна, избыток душ стекает в колбу.')),
        pylon_diagram('both', 'F0F', ('Two flasks', 'Две колбы'),
                      ('The upper flask supplies souls. The lower one collects the excess.',
                       'Верхняя колба отдаёт души, нижняя собирает излишки.'))]


def entry(path, name, icon, order, pages):
    key = path.replace('/', '.')
    title = name if isinstance(name, str) else tr(key + '.name', *name)
    for language_index, locale in enumerate(translations):
        output = []
        for page in pages:
            if isinstance(page, dict):
                output.append(page)
                continue
            for text in paginate(page[language_index]):
                text_key = f'guide.soulcatcherplus.{key}.page{len(output)}'
                translations[locale][text_key] = text.replace('%', '%%')
                output.append({'type': 'text', 'title': title, 'text': text_key})
        write(BOOK / f'{locale}/entries/{path}.json', {
            'name': title, 'category': 'soulcatcherplus:' + path.split('/')[0],
            'icon': icon, 'sortnum': order, 'pages': output})


def main():
    metadata = {
        'name': tr('name', "Soul Catcher's Notes", 'Записки ловца душ'),
        'landing_text': tr('landing',
            'Death leaves a trace that few can see. A scythe holds it, a cage gathers its energy, and a bestiary remembers the creatures you have caught.',
            'Смерть оставляет след, который умеют различать немногие. Коса позволяет удержать его, клетка собирает энергию, а бестиарий хранит память о пойманных существах.'),
        'subtitle': tr('subtitle', 'Soul Catcher Plus', 'Soul Catcher Plus'),
        'version': '0', 'i18n': True, 'show_progress': False, 'show_toasts': False,
        'pause_game': True, 'use_blocky_font': True,
        'creative_tab': 'soulcatcherplus' if MINECRAFT in ('1.16.5', '1.19.2') else 'soulcatcherplus:soulcatcherplus',
        'model': 'soulcatcherplus:soul_guide',
        'book_texture': 'patchouli:textures/gui/book_cyan.png',
        'header_color': '164F59', 'link_color': '006B83', 'link_hover_color': '159CA8'}
    if not LEGACY_BOOK:
        metadata['use_resource_pack'] = True
    write(BOOK_META / 'book.json', metadata)

    category('basics', ('The first bond', 'Первая связь'),
             ('Learn to catch a soul, summon a companion and lead your party.',
              'Узнай, как поймать душу, призвать спутника и вести свой отряд.'),
             'soulcatcherplus:soul_icon', 0)
    category('equipment', ("A catcher's tools", 'Снаряжение ловца'),
             ('Scythes, vessels and the drawings needed to make them.',
              'Косы, сосуды и чертежи для их создания.'), 'soulcatcherplus:soul_scythe', 1)
    category('enchantments', ('Enchantments', 'Зачарования'),
             ('Charms that strengthen your tools and the bonds with your companions.',
              'Чары, укрепляющие снаряжение и связь со спутниками.'), 'minecraft:enchanted_book', 2)
    category('forgotten', ('Soul Scrolls', 'Свитки душ'),
             ('Learn to read old seals, copy souls onto paper and find the Forgotten Souls.',
              'Как читать старые печати, переносить души на бумагу и находить Забытые души.'),
             'soulcatcherplus:soul_scroll', 3)
    category('devices', ('Functional Blocks', 'Функциональные блоки'),
             ('Additional blocks that use souls and their energy.',
              'Дополнительные блоки, которые используют души и их энергию.'),
             'soulcatcherplus:soul_pylon', 4)
    category('commands', ('Commands & debugging', 'Команды и отладка'),
             ('Administrative commands. Requires cheats or operator permission level 2.',
              'Команды администратора. Нужны включённые читы или права оператора уровня 2.'),
             'minecraft:experience_bottle', 5)

    entry('basics/capture', ('Your first soul', 'Первая душа'), 'soulcatcherplus:textures/entity/soul_remnant/small.png', 0, [
        ('Begin with simple equipment and your first soul. A good catcher learns to care for companions as well as summon them.$(br2)To catch a soul, you will need a scythe and a soul cage. Keep the cage in your offhand or on your hotbar.$(br2)Switch the scythe to Harvest mode and use it on a creature — right mouse button by default. If the creature dies while your mark is active, its soul appears where it fell, regardless of what killed it.$(br2)Only you can claim a soul bearing your mark. Use the scythe on it to preserve its form in your bestiary.$(br2)Victory energy goes to whoever gets credit for the kill.$(br2)Do not linger: an unattended trace will soon fade away.',
         'Начни с простого снаряжения и первой души. Хороший ловец умеет не только призывать спутников, но и беречь их.$(br2)Для ловли понадобятся коса и клетка душ. Держи клетку во второй руке или на панели быстрого доступа.$(br2)Переключи косу в режим «Сбор» и примени её к существу — по умолчанию правой кнопкой мыши. Если существо погибнет, пока действует метка, на месте гибели появится его душа. Причина смерти не важна.$(br2)Только ты можешь забрать душу с твоей меткой. Примени к ней косу, чтобы сохранить облик в бестиарии.$(br2)Энергию за победу получает тот, кому засчитано убийство.$(br2)Не медли: оставленный без внимания след вскоре рассеется.')])
    entry('basics/shrine', ('Abandoned shrine', 'Заброшенное святилище'), 'minecraft:soul_sand', 5, [
        ('Old catchers left small shrines among the trees and on the plains.$(br2)If you find one, look among the stones for soul sand. A little of it will help you make your first tools.',
         'Старые ловцы оставляли небольшие святилища среди деревьев и на равнинах.$(br2)Если встретишь такое святилище, поищи среди камней песок душ. Он пригодится для первых поделок.')])
    entry('basics/energy', ('Soul energy', 'Энергия душ'), 'soulcatcherplus:iron_soul_cage', 1, [
        ('Victories fill your cages with energy. Both you and your summoned companions can gather it.$(br2)This power sustains a summon. The mightier the creature, the more energy it takes to bring it back into the world.$(br2)A captured form remains in your bestiary. Once a bond is made, you can call upon that soul again, as long as you have the strength to summon it.',
         'Победы наполняют клетки энергией. Её собираешь и ты, и твои призванные спутники.$(br2)Эта сила поддерживает призыв. Чем могущественнее существо, тем больше энергии потребуется, чтобы вернуть его в мир.$(br2)Пойманный облик остаётся в бестиарии. Однажды установив связь, ты сможешь вновь обращаться к этой душе, пока хватает сил для призыва.')])
    entry('basics/collection', ('The bestiary', 'Бестиарий'), 'soulcatcherplus:soul_icon', 2, [
        ('Hold a scythe in either hand and open the bestiary with its assigned key — O by default.$(br2)Choose a captured soul and summon it. Make sure your party has room and your cages hold enough energy.',
         'Возьми косу в любую руку и открой бестиарий назначенной клавишей — по умолчанию O.$(br2)Выбери пойманную душу и призови её. Убедись, что в отряде есть свободное место, а в клетках достаточно энергии.'),
        ('The bestiary can remember several forms of the same creature. Look at their gear: a horse with a saddle can be kept as a separate form from one without. Especially mighty souls are marked in purple.',
         'Бестиарий может хранить несколько обликов одного существа. Присмотрись к снаряжению: лошадь с седлом и лошадь без него можно сохранить как разные облики. Особенно могучие души отмечены фиолетовым.'),
        ('Mark your favorite companions with a star. Here you can also change the color and transparency of their spectral forms or release an unwanted form forever.',
         'Отмечай любимых спутников звёздочкой. Здесь же можно настроить цвет и прозрачность призрачных обликов или навсегда отпустить ненужный облик.')])
    entry('basics/orders', ('Orders', 'Приказы'), 'soulcatcherplus:diamond_soul_scythe', 3, [
        ('With a scythe in hand, hold the command wheel key — R by default. Point at a companion, then at an order, and release the key.$(br2)Returning the pointer to the center clears your choice. All creatures lets you address the entire party.',
         'С косой в руке удерживай клавишу кольца приказов — по умолчанию R. Наведи указатель на спутника, затем на приказ и отпусти клавишу.$(br2)Возврат указателя в центр снимает выбор. «Все существа» позволяет обратиться ко всему отряду.'),
        ('$(thing)Follow$() — accompany you, defend you and help against those you strike.$(br2)$(thing)Aggressive$() — follow you and seek out hostile creatures. In both orders, a soul with a target can stay in the fight until it reaches its aggression limit.',
         '$(thing)Следовать$() — сопровождать тебя, защищать и помогать против тех, кого ты ударил.$(br2)$(thing)Агрессия$() — следовать за тобой и самостоятельно искать врагов. При обоих приказах душа с целью может продолжать бой в пределах дальности агрессии.'),
        ('Select a soul in the bestiary to set its ranges. $(thing)Teleport$() sets how far it can stray without a target. $(thing)Aggression$() sets how far it searches for enemies and how far it can chase them. Set a slider to Auto to restore the usual range.',
         'Выбери душу в бестиарии, чтобы настроить её дальности. $(thing)Перенос$() задаёт, как далеко она может уйти без цели. $(thing)Агрессия$() задаёт дальность поиска врагов и предел погони. Положение «Авто» возвращает обычную дальность.'),
        ('$(thing)Wait$() — stay in place and stop fighting.$(br2)$(thing)Guard$() — defend the place where you stood when giving the order. The companion watches for nearby monsters and pursues them around that post.',
         '$(thing)Ждать$() — оставаться на месте и прекратить бой.$(br2)$(thing)Охранять$() — защищать место, где ты стоял при отдаче приказа. Спутник ищет поблизости монстров и преследует их в пределах своего поста.'),
        ('$(thing)Teleport$() — bring a companion close, keeping its health and orders. A guard takes up a new post beside you.',
         '$(thing)Телепорт$() — вернуть спутника поближе, сохранив его здоровье и приказ. Страж займёт новый пост рядом с тобой.'),
        ('$(thing)Recall$() — end the summon without losing the captured form. Part of the companion\'s remaining strength returns as soul energy to your cages.',
         '$(thing)Отозвать$() — завершить призыв, сохранив пойманный облик. Часть оставшихся сил спутника вернётся в клетки энергией душ.'),
        ('$(thing)Attack a target$() — switch the scythe to Command mode and use it on an enemy — right mouse button by default. The addressed companions take that target and switch to Follow.$(br2)The other orders are also available in the bestiary — O by default.',
         '$(thing)Атаковать цель$() — переключи косу в командный режим и примени её к врагу — по умолчанию правой кнопкой мыши. Выбранные спутники возьмут эту цель и перейдут в режим «Следовать».$(br2)Остальные приказы доступны и в бестиарии — по умолчанию O.')])
    entry('basics/lifecycle', ("A soul's return", 'Возвращение души'), 'minecraft:clock', 4, [
        ('The death of a spectral body does not destroy its bond. The soul will need time to recover before answering your call again.$(br2)You can recall a companion before that happens, returning some energy to your cages. Leave room for it: any excess power will disperse.$(br2)If a companion is delayed on the road, use the Teleport order.',
         'Гибель призрачного тела не уничтожает установленную связь. Душе потребуется время, чтобы восстановиться и вновь ответить на твой зов.$(br2)Спутника можно отозвать заранее. Это позволит вернуть часть энергии в клетки. Позаботься, чтобы в них оставалось свободное место: лишняя сила рассеется.$(br2)Если спутник задержался в дороге, воспользуйся приказом «Телепорт».')])

    entry('equipment/scythes', ("A catcher's scythes", 'Косы ловца'), 'soulcatcherplus:supreme_soul_scythe', 0, [
        ('A scythe is both a weapon and a bond with your party. A finer tool lets you lead more companions.$(br2)Begin with an iron scythe. In time, diamond and netherite may take its place. A netherite scythe requires a smithing table and a diamond base.$(br2)The supreme scythe is made from bones and a Nether Star. It is a tool for a catcher ready to gather a powerful party.$(br2)Scythes accept sword enchantments. Do not neglect these charms when seeking dangerous prey.',
         'Коса служит оружием и удерживает связь с отрядом. Более совершенное орудие позволяет вести за собой больше спутников.$(br2)Начни с железной косы. Позже её место смогут занять алмазная и незеритовая. Для незеритовой понадобится кузнечный стол и алмазная основа.$(br2)Высшую косу создают из костей и звезды Незера. Это орудие для ловца, готового собрать вокруг себя сильный отряд.$(br2)Косы принимают зачарования мечей. Не пренебрегай чарами, отправляясь за опасной добычей.')])
    entry('equipment/cages', ('Soul cages', 'Клетки душ'), 'soulcatcherplus:supreme_soul_cage', 1, [
        ('The blue light inside a cage reveals the energy held within. A finer vessel can hold a greater reserve.$(br2)An iron cage will serve you at first. Diamond and netherite will prepare you for more demanding summons. The supreme cage is made from bones and a Nether Star.',
         'Голубое свечение внутри клетки выдаёт заключённую в ней энергию. Чем лучше сосуд, тем больший запас он способен удержать.$(br2)Железная клетка пригодится в начале пути. Алмазная и незеритовая позволят готовиться к более требовательным призывам. Высшую создают из костей и звезды Незера.'),
        ('The cages in your offhand and on your hotbar share one reserve. When one fills, the next takes the overflow. A demanding summon can draw from several cages at once.',
         'Клетки во второй руке и на панели быстрого доступа образуют общий запас. Когда одна клетка заполнится, энергия пойдёт в следующую. Для сложного призыва можно взять энергию сразу из нескольких клеток.'),
        *pylon_diagrams()])
    # Recipe-only entry: each pair of pages is a full spread, independent of prose pagination.
    entry('equipment/blueprints', ('Drawings', 'Чертежи'), 'minecraft:crafting_table', 2, [
        crafting('soul_scythe', 'diamond_soul_scythe'),
        crafting('iron_soul_cage', 'diamond_soul_cage'),
        crafting('netherite_soul_scythe', 'netherite_soul_cage', smithing=True),
        crafting('supreme_soul_scythe', 'supreme_soul_cage')])
    entry('equipment/guide', ('A new copy', 'Новая копия'), 'patchouli:guide_book{"patchouli:book":"soulcatcherplus:soul_guide"}', 3, [
        ('If these notes are lost, combine an ordinary book with soul sand.$(br2)May the new book serve you on your travels — or reach someone just beginning to hear the souls.',
         'Если эти записи будут потеряны, соедини обычную книгу с песком душ.$(br2)Пусть новая книга послужит тебе в дороге — или достанется тому, кто только начинает слышать души.'), crafting('soul_guide')])

    entry('equipment/totem', ('Soul Sacrifice Totem', 'Жертвенный тотем'), 'soulcatcherplus:soul_sacrifice_totem', 5, [
        ('Hold the totem in either hand. Keep a charged cage in your other hand or on your hotbar.$(br2)The star draws from the cage to save you from a fatal blow. The totem can be used again.',
         'Держи тотем в руке, а клетку — в другой руке или на панели быстрого доступа.$(br2)При смертельном ударе звезда берёт энергию клетки и спасает тебя. Тотем остаётся цел.'),
        crafting('soul_sacrifice_totem')])
    entry('equipment/hoe', ('Soulbound Hoe', 'Мотыга душ'), 'soulcatcherplus:soulbound_hoe', 6, [
        ('Sneak and use the hoe on a plant to feed it as you would with bone meal.$(br2)Keep a charged cage in your other hand or on your hotbar.',
         'Крадучись, примени мотыгу к растению как костную муку.$(br2)Для подкормки держи заряженную клетку в другой руке или на панели быстрого доступа.'),
        crafting('soulbound_hoe', smithing=True)])
    entry('equipment/bow', ('Soul Energy Bow', 'Лук душ'), 'soulcatcherplus:soul_energy_bow', 7, [
        ('Each shot costs 5 souls and marks the mob it hits. Keep a charged cage in your other hand or on your hotbar.$(br2)Bow kills replenish souls even with your scythe put away.',
         'Выстрел стоит 5 душ. При попадании снаряд ставит на моба метку души. Держи заряженную клетку в другой руке или на панели быстрого доступа.$(br2)Победа из лука пополнит запас душ, даже если коса убрана.'),
        crafting('soul_energy_bow', smithing=True)])
    entry('equipment/seal', ('Soul Seal', 'Печать души'), 'soulcatcherplus:soul_seal', 8, [
        ('A soul can learn to carry new gear. Use a seal on your summoned companion to record its current state in the bestiary.$(br2)If you fit your horse with armor and press a seal to it, it can return with that armor the next time you summon it.',
         'Спутник может обзавестись новым снаряжением. Примени печать к своей призванной душе, чтобы бестиарий запомнил её нынешний облик.$(br2)Если надеть на лошадь броню и приложить печать, она сможет вернуться в этой броне при следующем призыве.'),
        crafting('soul_seal')])
    entry('equipment/conduit', ('Soul Conduit', 'Проводник душ'), 'soulcatcherplus:soul_conduit', 9, [
        ('A fragment of a scythe can carry its bond into another item. At a smithing table, put your chosen item in the base slot and the conduit in the addition slot.',
         'Осколок косы может передать её силу другому предмету. На кузнечном столе положи предмет в паз для основы, а проводник в паз для материала.'),
        ('An item bearing $(thing)Soul Medium$() lets you catch souls and give orders as you would with a scythe. While held, it provides one companion slot before armor enchantments.',
         'Предмет с эффектом «$(thing)Проводник душ$()» позволяет ловить души и отдавать приказы, как с косой. Пока он в руке, он даёт одно место в отряде без учёта чар на броне.'),
        crafting('soul_conduit')])

    entry('enchantments/harvester', ('Soul Harvester', 'Жнец душ'), 'soulcatcherplus:soul_scythe', 0, [
        ('An enchanted scythe helps draw more energy from your victories.$(br2)Keep it in your hand when going into battle, and your cage will fill more generously.',
         'Зачарованная коса помогает извлекать больше энергии из одержанных побед.$(br2)Держи её в руке, отправляясь в бой, — и клетка будет наполняться щедрее.')])
    entry('enchantments/capacity', ('Soul Capacity', 'Вместимость душ'), 'soulcatcherplus:diamond_soul_cage', 1, [
        ('These charms let a cage hold more energy.$(br2)They are especially useful to a catcher who travels far from home and prepares a reserve for the summons ahead.',
         'Эти чары позволяют клетке удерживать больше энергии.$(br2)Они особенно полезны ловцу, который привык уходить далеко от дома и заранее готовит запас для будущих призывов.')])
    entry('enchantments/slots', ('Soul Slot', 'Узы душ'), 'minecraft:diamond_chestplate', 2, [
        ('These charms are woven into armor to strengthen the bond between a catcher and their companions.$(br2)Wearing enchanted armor lets you sustain a larger party. A good scythe alone may not be enough for someone who wishes to lead many.',
         'Эти чары вплетают в броню, чтобы укрепить связь между ловцом и его спутниками.$(br2)Надетые зачарованные доспехи позволяют поддерживать больший отряд. Одной хорошей косы не всегда достаточно тому, кто желает вести за собой многих.')])

    entry('forgotten/scrolls', ('Reading a seal', 'Как открыть свиток'), 'soulcatcherplus:soul_scroll', 0, [
        ('Some souls have survived in old scrolls. Before breaking a seal, read which creature is bound to it.$(br2)Take the scroll in hand and use it. The seal will break, and the form held within will appear in your bestiary. You will still need energy and room in your party to summon it.',
         'Некоторые души сохранились в старых свитках. Прежде чем разрушить печать, прочитай, какое существо связано с ней.$(br2)Возьми свиток в руку и используй его. Печать разрушится, а заключённый в ней облик появится в бестиарии. Для призыва всё ещё понадобятся энергия и свободное место в отряде.'),
        {'type': 'text', 'title': 'guide.soulcatcherplus.forgotten.scrolls.name',
         'text': tr('forgotten.scrolls.page2',
                    'Forgotten Soul Scrolls occasionally turn up in chests. Most seals open right away.$(br2)If the seal has faded, see the Soul Wyrm entry. Releasing this soul takes a journey to the End.',
                    'Свитки Забытых душ изредка встречаются в сундуках. Большинство печатей можно открыть сразу.$(br2)Если печать выцвела, загляни в раздел «Вирм душ». Чтобы освободить эту душу, придётся отправиться в Край.')}])
    entry('forgotten/altar', ('Soul Transfer Altar', 'Алтарь переноса душ'), 'soulcatcherplus:soul_transfer_altar', 1, [
        ('Place paper and a charged cage on the altar. Choose a form from your bestiary and pay the cost shown to make a scroll.$(br2)The form stays in your bestiary. You can give the copy to another catcher.',
         'Положи в алтарь бумагу и заряженную клетку. Выбери облик из бестиария и создай свиток за указанную цену.$(br2)Облик останется у тебя. Копию можно передать другому ловцу.'),
        crafting('soul_transfer_altar')])
    entry('forgotten/raven', ('Soul Raven', 'Призрачный ворон'), 'soulcatcherplus:forgotten_soul_scroll', 2, [
        ('The raven watches for spoils from your shoulder. It can slip through walls to find dropped items and souls you can claim.',
         'Ворон высматривает добычу с твоего плеча. Он может пролететь сквозь стену за брошенными предметами и душами, которые ты можешь забрать.'),
        ('The raven brings back several finds at a time. If your pack is full, it leaves the spoils at your feet.$(br2)Keep a cage to receive the souls it brings.',
         'Ворон приносит по нескольку находок за раз. Если сумка полна, он оставит добычу у твоих ног.$(br2)Чтобы принимать принесённые души, держи при себе клетку.')])
    entry('forgotten/courier', ('Soul Courier', 'Призрачный курьер'), 'minecraft:ender_chest', 3, [
        ('A little skeleton carries an Ender Chest much heavier than itself. Use the courier to reach your storage far from home.$(br2)Other travelers can call upon it too. Each will see their own belongings.$(br2)The courier waits patiently while its chest is open. Even if its summon ends, the contents of your storage will remain safe.',
         'Маленький скелет несёт эндер-сундук, который заметно тяжелее его самого. Воспользуйся курьером, чтобы добраться до своего хранилища вдали от дома.$(br2)Другие путешественники тоже могут обращаться к нему. Каждый увидит собственные вещи.$(br2)Пока сундук открыт, курьер терпеливо ждёт. Даже если его призыв оборвётся, содержимое хранилища останется в сохранности.')])
    entry('forgotten/shaman', ('Soul Shaman', 'Призрачный шаман'), 'minecraft:soul_torch', 4, [
        ('The shaman accompanies your party with a staff and an amulet. Its rites strengthen you and your allied souls, helping them fight and recover from wounds.$(br2)Stay nearby to keep its aid close at hand.$(br2)The shaman itself avoids combat. See to its protection, and it will care for those you lead.',
         'Шаман сопровождает отряд с посохом и амулетом. Своими обрядами он укрепляет тебя и союзные души, помогая им сражаться и оправляться от ран.$(br2)Держись поблизости, чтобы его помощь не прерывалась.$(br2)Сам шаман избегает боя. Позаботься о его защите — и он позаботится о тех, кого ты ведёшь за собой.')])
    entry('forgotten/wyrm', ('Soul Wyrm', 'Вирм душ'), 'soulcatcherplus:inactive_soul_scroll', 5, [
        {'type': 'text', 'title': 'guide.soulcatcherplus.forgotten.wyrm.name',
         'text': tr('forgotten.wyrm.page0',
                    'Soul Wyrms wander between planes of existence. Look for an $(item)Inactive Soul Scroll$() with a faded seal in Overworld chests.$(br2)Stand at the edge of an island in the End and throw the scroll into the void. When it vanishes, the wyrm’s soul appears before you.',
                    'Вирмы душ странствуют между планами бытия. В сундуках обычного мира можно найти $(item)Неактивный свиток душ$() с выцветшей печатью.$(br2)В Крае подойди к краю острова и выброси свиток в пустоту. Когда он исчезнет, перед тобой появится душа вирма.')},
        {'type': 'text', 'title': 'guide.soulcatcherplus.forgotten.wyrm.name',
         'text': tr('forgotten.wyrm.page1',
                    'Ride a wyrm and you may borrow its power for a few fleeting moments.$(br2)Your ties to the material world loosen, and you can move freely $(l)in spirit form$().',
                    'Оседлав вирма, ты можешь ненадолго позаимствовать его силу.$(br2)Твоя связь с материальным миром ослабевает, и ты можешь свободно двигаться $(l)в облике души$().')}])

    entry('devices/pylon', ('Soul Pylon', 'Пилон душ'), 'soulcatcherplus:soul_pylon', 0, [
        ('Open the pylon and place a soul scroll and a charged cage inside. The pylon draws from the cage to summon a guardian to patrol nearby.',
         'Открой меню пилона и вложи в него свиток души и заряженную клетку. Пилон черпает энергию из клетки и призывает стража, который охраняет окрестности.'),
        ('Victories replenish the cage. A fallen guardian can return while energy remains.$(br2)A raven gathers items and leaves them around its pylon.',
         'Победы стража наполняют клетку. Павшего стража можно призвать снова, пока есть энергия.$(br2)Ворон собирает предметы и оставляет их вокруг пилона.'),
        crafting('soul_pylon')])
    entry('devices/flask', 'block.soulcatcherplus.soul_flask', 'soulcatcherplus:soul_flask', 5, [
        {'type': 'text', 'title': 'block.soulcatcherplus.soul_flask',
         'text': tr('devices.flask.page0',
                    'A flask holds up to 5,000 souls. Each lit mark represents 1,000 souls.$(br2)Right-click with a cage to fill the cage. Sneak and right-click to transfer souls from the cage into the flask.$(br2)Breaking the flask preserves its contents. Hover over the item to see the exact amount.',
                    'Колба вмещает до 5 000 душ. Каждое светящееся деление соответствует 1 000 душ.$(br2)Нажмите ПКМ с клеткой в руке, чтобы наполнить клетку. Зажмите Shift и нажмите ПКМ, чтобы перелить души из клетки в колбу.$(br2)При разрушении колба сохраняет души. Наведите курсор на предмет, чтобы узнать точный запас.')},
        {'type': 'text', 'title': 'block.soulcatcherplus.soul_pylon',
         'text': tr('devices.flask.page1',
                    'Place a flask directly above the pylon to cover any shortfall in the cage when summoning a guardian.$(br2)A flask directly below collects excess energy from victories once the cage is full.$(br2)Both flasks can work at once. The pylon still needs a cage and a scroll.',
                    'Поставь колбу прямо над пилоном. Если в клетке не хватит энергии для призыва, пилон возьмёт из колбы только недостающее.$(br2)Колба прямо под пилоном принимает избыток энергии за победы стража, когда клетка заполнена.$(br2)Можно поставить обе колбы сразу. Клетка и свиток всё равно нужны.')},
        crafting('soul_flask'), *pylon_diagrams()])
    entry('devices/projector', ('Soul Projector', 'Проектор душ'), 'soulcatcherplus:soul_projector', 1, [
        ('Place a scroll inside to display an image of its soul above the projector.',
         'Вставь свиток, чтобы увидеть облик души над проектором.'),
        crafting('soul_projector', 'quartz_soul_projector')])
    entry('devices/furnace', ('Soul-Fueled Furnace', 'Печь душ'), 'soulcatcherplus:soul_fueled_furnace', 2, [
        ('Put a charged soul cage in the lower slot to feed the blue flame.',
         'Голубое пламя питается энергией душ. Для плавки вставь заряженную клетку в нижний паз печи.'),
        crafting('soul_fueled_furnace')])

    entry('commands/energy', ('Set soul energy', 'Запас энергии'), 'soulcatcherplus:iron_soul_cage', 0, [
        ('$(thing)/soulcatcher energy <amount>$()$(br2)Sets your combined cage reserve to the given amount.$(br2)Example:$(br)/soulcatcher energy 500',
         '$(thing)/soulcatcher energy <число>$()$(br2)Устанавливает общий запас клеток равным указанному числу.$(br2)Пример:$(br)/soulcatcher energy 500'),
        ('The command fills the offhand cage first, then hotbar cages from left to right. The input range is 0 to 1000000, bounded by the cages’ combined capacity. Zero empties them.',
         'Команда заполняет сначала клетку во второй руке, затем клетки на панели быстрого доступа слева направо. Допустимы числа от 0 до 1000000 в пределах общей вместимости. Ноль опустошает клетки.'),
        ('This command acts on the player running it.$(br2)From the server console, run it as a player:$(br)/execute as Steve run soulcatcher energy 500',
         'Команда работает с клеткой игрока, от имени которого выполняется.$(br2)Из консоли сервера можно выполнить её от имени игрока:$(br)/execute as Steve run soulcatcher energy 500')])
    entry('commands/scroll', ('Give a soul scroll', 'Выдача свитков'), 'soulcatcherplus:soul_scroll', 1, [
        ('$(thing)/soulcatcher scroll <mob> [player]$()$(br2)Gives one scroll containing the default form of that mob. Use the scroll to add its soul to the bestiary.$(br2)Without a recipient, the scroll goes to you. From the console, specify a player name or a selector for one player.',
         '$(thing)/soulcatcher scroll <моб> [игрок]$()$(br2)Выдаёт один свиток с обычным обликом указанного моба. Чтобы добавить душу в бестиарий, используй свиток.$(br2)Без получателя свиток выдаётся тебе. В консоли укажи ник или селектор одного игрока.'),
        ('Use an entity ID from Minecraft or an installed mod. Use Tab (default) to complete IDs and recipients.$(br2)Examples:$(br)/soulcatcher scroll minecraft:creeper$(br2)/soulcatcher scroll twilightforest:naga Steve',
         'Укажи ID моба из Minecraft или установленного мода. Для автодополнения ID и получателей по умолчанию используется Tab.$(br2)Примеры:$(br)/soulcatcher scroll minecraft:creeper$(br2)/soulcatcher scroll twilightforest:naga Steve'),
        ('The namespace@mob form is also accepted:$(br)minecraft@creeper$(br2)The command chooses a normal, boss or Forgotten Soul scroll automatically. If the recipient has no room for it, free inventory space and try again.$(br2)The ID must refer to a mob, not an item or projectile.',
         'Вместо двоеточия можно использовать @:$(br)minecraft@creeper$(br2)Обычный, боссовый или забытый свиток выбирается автоматически. Если места нет, освободи инвентарь получателя и повтори команду.$(br2)ID должен указывать на моба, а не на предмет или снаряд.')])

    russian_names = {
        'entity.soulcatcherplus.soul_raven': 'Призрачный ворон',
        'entity.soulcatcherplus.soul_courier': 'Призрачный курьер',
        'entity.soulcatcherplus.soul_shaman': 'Призрачный шаман',
        'enchantment.soulcatcherplus.soul_capacity': 'Вместимость душ',
        'enchantment.soulcatcherplus.soul_harvester': 'Жнец душ',
        'enchantment.soulcatcherplus.soul_slot': 'Узы душ',
        'command.soulcatcherplus.qa.raven': 'Призрачный ворон добавлен в бестиарий.',
        'screen.soulcatcherplus.appearance_hex': 'Код цвета'}
    for locale, new in translations.items():
        path = LANG / f'{locale}.json'
        current = {key: value for key, value in json.loads(path.read_text(encoding='utf-8')).items()
                   if not key.startswith('guide.soulcatcherplus.')}
        if locale == 'ru_ru':
            current.update({key: value for key, value in russian_names.items() if key in current})
        current.update(new)
        write(path, current)
    print(f'Generated {len(list((BOOK/"en_us/entries").rglob("*.json")))} entries, '
          f'{len(list((BOOK/"en_us/categories").glob("*.json")))} categories and two localizations for {MINECRAFT}.')


if __name__ == '__main__':
    main()
