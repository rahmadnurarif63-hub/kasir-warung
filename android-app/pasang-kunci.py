"""Pasang kunci rahasia ke android/app/build.gradle (dipanggil dari apk.yml).
Pakai: python3 pasang-kunci.py <build.gradle> <file.p12>
Password dibaca Gradle dari variabel lingkungan APK_KEY_PASS (tidak ditulis ke file)."""
import re, sys
p, ks = sys.argv[1], sys.argv[2]
s = open(p).read()
assert 'signingConfigs' not in s, 'signingConfigs sudah ada'
blk = ('android {\n    signingConfigs {\n        release {\n'
       f"            storeFile file('{ks}')\n"
       "            storePassword System.getenv('APK_KEY_PASS')\n"
       "            keyAlias 'kasir'\n"
       "            keyPassword System.getenv('APK_KEY_PASS')\n"
       '        }\n    }')
s, n1 = re.subn(r'^android \{', blk, s, count=1, flags=re.M)
s, n2 = re.subn(r'(buildTypes \{\s*release \{)', r'\1\n            signingConfig signingConfigs.release', s, count=1)
assert n1 == 1 and n2 == 1, (n1, n2)
open(p, 'w').write(s)
print('Kunci rahasia dipasang ke', p)
