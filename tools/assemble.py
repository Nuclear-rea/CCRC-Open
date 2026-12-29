"""Apply the open CCRC changes to a locally supplied 0.2.177 base. Python 3.11+."""
from pathlib import Path
import hashlib, json, os, subprocess, zipfile

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / 'libs/CCRC-0.2.177-CCNR-RP-2.35.0.jar'
BUILD = ROOT / 'build'
OUT = BUILD / BASE.name.replace('0.2.177', '0.2.178')
EXPECTED = json.loads((ROOT / 'tools/expected.json').read_text(encoding='utf-8'))

def digest(data):
    return hashlib.sha256(data).hexdigest()

def check(condition, message):
    if not condition:
        raise RuntimeError(message)

def main():
    check(digest(BASE.read_bytes()) == 'c7bf0f5a3f5d5cdfab9326a565f73bd8f25d93e38493efc155bffbd9045bd7a8', 'Wrong base JAR')
    asm = BUILD / 'tools/asm-9.9.1.jar'
    work = BUILD / 'lighting'
    work.mkdir(parents=True, exist_ok=True)
    sources = sorted((ROOT / 'tools/lighting').glob('*.java'))
    subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-proc:none', '-cp', os.pathsep.join(map(str, (asm, BASE))), '-d', 'classes2', *sources], cwd=work, check=True)
    subprocess.run(['java', '-cp', os.pathsep.join(('classes2', str(asm))), 'Patch2', BASE], cwd=work, check=True)
    changes = {}
    with zipfile.ZipFile(BASE) as old:
        original = set(old.namelist())
        for part in (BUILD / 'libs/panel.jar', work / 'candidate2.jar'):
            with zipfile.ZipFile(part) as delta:
                for name in delta.namelist():
                    if not name.endswith('.class'):
                        continue
                    check(name.startswith('com/cc_rc/') and name not in changes, name)
                    content = delta.read(name)
                    if name not in original or content != old.read(name):
                        changes[name] = content
        for name in ('META-INF/MANIFEST.MF', 'META-INF/mods.toml'):
            changes[name] = old.read(name).replace(b'0.2.177', b'0.2.178')
        actual = {n:digest(v) for n,v in changes.items()}
        check(set(actual) == set(EXPECTED), 'Unexpected file list: ' + str(set(actual) ^ set(EXPECTED)))
        mismatches = [n for n in actual if actual[n] != EXPECTED[n]]
        if mismatches:
            print('Local changes or compiler differences:', mismatches)
        temp = OUT.with_suffix('.tmp')
        with zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED) as result:
            for name in dict.fromkeys(old.namelist() + list(changes)):
                result.writestr(name, changes[name] if name in changes else old.read(name))
        with zipfile.ZipFile(temp) as result:
            check(result.testzip() is None and set(result.namelist()) == original | set(changes), 'Bad archive')
            for name in result.namelist():
                check(result.read(name) == (changes[name] if name in changes else old.read(name)), name)
        temp.replace(OUT)
        print(OUT.name, len(changes), 'entries changed,', len(mismatches), 'different from reference')

if __name__ == '__main__':
    main()
