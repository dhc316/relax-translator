from pathlib import Path
import subprocess, shutil, json, hashlib, ctypes, os

ROOT = Path(__file__).resolve().parent.parent

def short_path(path):
    buffer = ctypes.create_unicode_buffer(32768)
    length = ctypes.windll.kernel32.GetShortPathNameW(str(path), buffer, len(buffer))
    if not 0 < length < len(buffer):
        raise RuntimeError("Unable to resolve short project path for aapt")
    return Path(buffer.value)

SHORT = short_path(ROOT)
assert SHORT.samefile(ROOT)
OUT = ROOT / 'artifacts/v1.3.1'
EVIDENCE = OUT / 'verification'
EVIDENCE.mkdir(parents=True, exist_ok=True)
assert 'BUILD SUCCESSFUL' in (ROOT / '.local/v131-release-build.log').read_text(encoding='utf-8', errors='replace')
apk = SHORT / 'android/app/build/outputs/apk/release/app-release.apk'
tools = SHORT / '.local/sdk/build-tools/35.0.0'
badging = subprocess.check_output([str(tools / 'aapt.exe'), 'dump', 'badging', str(apk)]).decode('utf-8')
assert "versionCode='13' versionName='1.3.1'" in badging
assert "application-label:'轻松翻译'" in badging
assert "application-label-en:'Relax Translator'" in badging
assert "application-label-ja:'らくらく翻訳'" in badging
assert "package: name='com.yijian.translate'" in badging
signature = subprocess.check_output([
    str(Path(os.environ.get('JAVA_HOME', 'C:/Program Files/Java/jdk-21')) / 'bin/java.exe'),
    '-jar', str(tools / 'lib/apksigner.jar'), 'verify', '--verbose', '--print-certs', str(apk)
]).decode('utf-8')
assert 'Verified using v2 scheme (APK Signature Scheme v2): true' in signature
assert '2071eef5007ad70a305d75e2b11ac60b56ea277667c81833cc57a72f7f9487c1' in signature
(EVIDENCE / 'apk-badging.txt').write_text(badging, encoding='utf-8')
(EVIDENCE / 'apk-signature.txt').write_text(signature, encoding='utf-8')
target = OUT / 'relax-translator-v1.3.1.apk'
shutil.copy2(apk, target)
print(json.dumps({'version': '1.3.1', 'versionCode': 13, 'signed': True, 'bytes': target.stat().st_size, 'sha256': hashlib.sha256(target.read_bytes()).hexdigest()}))
