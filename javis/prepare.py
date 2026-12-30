"""Apply text and locale changes to the decoded Eta 4.0.3 release."""
from pathlib import Path as P
from lxml import etree as E
import re
root=P('decoded/res')
source=P(__file__).resolve().parents[1]/'app/src/main/res'
def edit(p,func):
    s=p.read_text()
    t=func(s)
    if t!=s:p.write_text(t)
edit(root/'xml/locales_config.xml',lambda s:s if 'name="vi"' in s else s.replace('<locale android:name="en" />','<locale android:name="en" />\n    <locale android:name="vi" />'))
def change(x):
    x=re.sub('(?<![A-Za-z0-9/_])Eta(?![A-Za-z0-9/_])','Javis III',x)
    return re.sub(r'(<string name="ui_about_github_star_hint">).*?(</string>)',lambda m:m[1]+hint+m[2],x)
for folder in ['values','values-b+zh+Hans','values-b+zh+Hant']:
    hint=E.parse(source/folder/'strings.xml').find('string[@name="ui_about_github_star_hint"]').text
    for p in (root/folder).glob('*.xml'):
        if p.stem not in ['public','styles','attrs','colors','ids']:edit(p,change)

# R8 removed unused strings in the official package. Keep all original numeric IDs.
names={(v.get('type'),v.get('name')) for v in E.parse(root/'values/public.xml').getroot()}
tree=E.parse(source/'values-vi/javis_vi.xml')
for t in list(tree.getroot()):
    if (t.tag,t.get('name')) not in names:
        tree.getroot().remove(t)
(root/'values-vi').mkdir(exist_ok=True)
E.indent(tree,'    ')
tree.write(root/'values-vi/javis_vi.xml',encoding='UTF-8',xml_declaration=True,pretty_print=True)
print(len(tree.getroot()),'Vietnamese entries in APK')

# Separate launcher and accessibility names make it possible to keep both installations.
for p in root.glob('values*/strings.xml'):
    edit(p,lambda s:re.sub(r'(<string name="(?:app_name|agent_accessibility_label)"[^>]*>[^<]*?)Javis III(?! Side)',r'\1Javis III Side D',s))

# License for the bundled pinned Shizuku API artifacts.
from shutil import copyfile
copyfile(source.parent/'assets/licenses/shizuku-api-MIT.txt', root.parent/'assets/licenses/shizuku-api-MIT.txt')
