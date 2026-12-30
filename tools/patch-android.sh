#!/usr/bin/env bash
# Res Control: pengubah resolusi dan DPI lewat Shizuku.
set -e
DIR=android/app/src/main/java/com/demo/resctrl
RES=android/app/src/main/res

mkdir -p "$DIR" "$RES/drawable" "$RES/mipmap-anydpi-v26"
cp tools/java/*.java "$DIR/"

cat > "$RES/drawable/ic_logo_fg.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#00000000"
        android:strokeColor="#34D399"
        android:strokeWidth="5"
        android:strokeLineJoin="round"
        android:pathData="M30,38h48v32h-48z" />
    <path
        android:fillColor="#059669"
        android:pathData="M44,78h20v6h-20z" />
</vector>
XML

for n in ic_launcher ic_launcher_round; do
cat > "$RES/mipmap-anydpi-v26/$n.xml" <<'XML'
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@android:color/black" />
    <foreground android:drawable="@drawable/ic_logo_fg" />
</adaptive-icon>
XML
done

python3 - <<'PY'
import re
p = 'android/app/build.gradle'
s = open(p, encoding='utf-8').read()
if 'rikka.shizuku' not in s:
    s = re.sub(r'(dependencies\s*\{)', r"\1\n    implementation 'dev.rikka.shizuku:api:13.1.5'", s, count=1)
    open(p, 'w', encoding='utf-8').write(s)

p2 = 'android/app/src/main/AndroidManifest.xml'
s2 = open(p2, encoding='utf-8').read()
if 'FloatPanel' not in s2:
    head = ('<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />\n'
            '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />\n'
            '    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />\n'
            '    <application')
    svc = ('    <service android:name=".FloatPanel" android:exported="false" '
           'android:foregroundServiceType="specialUse">\n'
           '            <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" '
           'android:value="resolution_panel" />\n'
           '        </service>\n'
           '    </application>')
    s2 = s2.replace('<application', head, 1)
    s2 = s2.replace('</application>', svc, 1)
s2 = s2.replace('@style/AppTheme.NoActionBarLaunch', '@android:style/Theme.DeviceDefault.NoActionBar')
open(p2, 'w', encoding='utf-8').write(s2)

q = 'android/app/src/main/res/values/strings.xml'
t = open(q, encoding='utf-8').read()
t = re.sub(r'(<string name="app_name">).*?(</string>)', r'\1Res Control\2', t)
t = re.sub(r'(<string name="title_activity_main">).*?(</string>)', r'\1Res Control\2', t)
open(q, 'w', encoding='utf-8').write(t)
print('Res Control dipatch')
PY
