#!/usr/bin/env python3
"""Generate fixed native keyboard XML layouts; no runtime dependency."""
from pathlib import Path
from xml.etree.ElementTree import Element, SubElement, tostring

root = Path(__file__).resolve().parent
out = root / 'res'
for d in ['xml', 'drawable', 'layout', 'values', 'values-night']:
    (out / d).mkdir(parents=True, exist_ok=True)
ns = 'http://schemas.android.com/apk/res/android'

def keyboard(name, rows, numeric=False):
    kb = Element('Keyboard', {'xmlns:android': ns, 'android:keyWidth':'10%p', 'android:keyHeight':'52dp', 'android:horizontalGap':'0dp', 'android:verticalGap':'7dp'})
    for ri, row in enumerate(rows):
        r = SubElement(kb, 'Row')
        for label, code, width, gap in row:
            a = {'android:keyLabel': ('\\' + label if label[:1] in ('@', '?') else label), 'android:codes':str(code), 'android:keyWidth':f'{width}%p'}
            if gap: a['android:horizontalGap'] = f'{gap}%p'
            if code == -5: a['android:isRepeatable'] = 'true'
            if code == -1: a['android:isModifier'] = 'true'
            if code == 32: a['android:isRepeatable'] = 'false'
            SubElement(r, 'Key', a)
    (out/'xml'/f'{name}.xml').write_bytes(tostring(kb, encoding='utf-8', xml_declaration=True))

def chars(s, width=10, gap=0):
    return [(c, ord(c), width, gap if i == 0 else 0) for i,c in enumerate(s)]

bottom = [('123',-2,13,0), ('☺',-104,12,0), ('dấu cách',32,49,0), ('Nhập',10,26,0)]
globe = [('◎',-101,15,0), ('⌄',-103,15,70)]
keyboard('letters', [chars('qwertyuiop'), chars('asdfghjkl',10,5), [('⇧',-1,13,0)]+chars('zxcvbnm',10)+[('⌫',-5,13,4)], bottom, globe])
keyboard('symbols', [chars('1234567890'), chars('-/:;()₫&@"'), [('#+=',-102,15,0)]+chars('.,?!\'',14)+[('⌫',-5,15,0)], [('ABC',-2,13,0),('☺',-104,12,0),('dấu cách',32,49,0),('Nhập',10,26,0)],globe])
keyboard('extra', [chars('[]{}#%^*+='), chars('_\\|~<>€£¥•'), [('123',-102,15,0)]+chars('.,?!\'',14)+[('⌫',-5,15,0)], [('ABC',-2,13,0),('☺',-104,12,0),('dấu cách',32,49,0),('Nhập',10,26,0)],globe])
keyboard('numbers', [chars('123',33), chars('456',33),chars('789',33), [('-',45,25,0),('0',48,25,0),('.',46,25,0),('⌫',-5,25,0)], [('◎',-101,20,0), ('ABC',-2,20,0), ('Nhập',10,60,0)]],True)
keyboard('phone', [chars('123',33),chars('456',33),chars('789',33),[('+',43,25,0),('0',48,25,0),('#',35,25,0),('⌫',-5,25,0)], [('*',42,20,0),('ABC',-2,20,0),('Nhập',10,60,0)]],True)

for directory, colors in [('values', ('#D1D3D9','#FFFFFF','#ACB0B9','#111111','#BBC1CB','#777980')), ('values-night', ('#303030','#6B6B6B','#484848','#FFFFFF','#909090','#181818'))]:
    bg,key,modifier,text,pressed,shadow=colors
    (out/directory/'colors.xml').write_text(f'''<resources>
<color name="background">{bg}</color><color name="key">{key}</color>
<color name="modifier">{modifier}</color><color name="text">{text}</color>
<color name="pressed">{pressed}</color><color name="shadow">{shadow}</color>
</resources>''')
(out/'drawable'/'key.xml').write_text('''<selector xmlns:android="http://schemas.android.com/apk/res/android">
<item android:state_pressed="true"><inset android:insetLeft="3dp" android:insetRight="3dp"><shape><solid android:color="@color/pressed"/><corners android:radius="5dp"/><padding android:left="0dp" android:right="0dp" android:top="0dp" android:bottom="0dp"/></shape></inset></item>
<item><inset android:insetLeft="3dp" android:insetRight="3dp"><shape><solid android:color="@color/key"/><corners android:radius="5dp"/><padding android:left="0dp" android:right="0dp" android:top="0dp" android:bottom="0dp"/></shape></inset></item>
</selector>''')
(out/'layout'/'keyboard.xml').write_text('''<vn.banphim.nhe.KeyboardView xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="match_parent" android:layout_height="wrap_content" android:keyBackground="@drawable/key" android:keyTextColor="@color/text" android:keyTextSize="24sp" android:labelTextSize="16sp" android:keyPreviewLayout="@null" android:paddingTop="8dp" android:paddingBottom="4dp" android:background="@color/background"/>''')
(out/'layout'/'preview.xml').write_text('''<TextView xmlns:android="http://schemas.android.com/apk/res/android" android:layout_width="52dp" android:layout_height="wrap_content" android:gravity="center" android:background="@drawable/key" android:textColor="@color/text" android:textSize="34sp"/>''')
(out/'drawable'/'icon.xml').write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="48dp" android:height="48dp" android:viewportWidth="48" android:viewportHeight="48"><path android:fillColor="#303030" android:pathData="M0,0h48v48h-48z"/><path android:fillColor="#eeeeee" android:pathData="M5,12h38v25h-38z"/><path android:fillColor="#555555" android:pathData="M9,16h5v4h-5zM17,16h5v4h-5zM25,16h5v4h-5zM33,16h5v4h-5zM9,23h5v4h-5zM17,23h5v4h-5zM25,23h5v4h-5zM33,23h5v4h-5zM13,30h22v3h-22z"/></vector>''')
print('Generated five keyboard layouts and light/dark key resources')
