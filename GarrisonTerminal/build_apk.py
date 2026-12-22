"""Dependency-free Android build using official SDK tools and JDK 17+."""
import argparse, pathlib, subprocess, zipfile, os, shutil, xml.etree.ElementTree as ET
p=argparse.ArgumentParser()
p.add_argument('--java-home',required=True)
p.add_argument('--android-jar',required=True)
p.add_argument('--build-tools',required=True)
p.add_argument('--output',required=True)
p.add_argument('--keystore',required=True,help='Local development keystore; never include it in source archives')
a=p.parse_args(); root=pathlib.Path(__file__).resolve().parent
jdk=pathlib.Path(a.java_home);bt=pathlib.Path(a.build_tools);android=pathlib.Path(a.android_jar).resolve()
build=(root/'.build').resolve()
assert build.parent==root and build.name=='.build'
if build.exists():shutil.rmtree(build)
build.mkdir()
env=os.environ.copy();env['JAVA_HOME']=str(jdk);env['PATH']=str(jdk/'bin')+os.pathsep+env['PATH']
def exe(name):return name+('.exe' if os.name=='nt' else '')
def run(*args):subprocess.run([str(x) for x in args],check=True,env=env)
src=root/'app/src/main'
run(bt/exe('aapt2'),'compile','--dir',src/'res','-o',build/'resources.zip')
generated=build/'generated';generated.mkdir(exist_ok=True)
ET.register_namespace('android','http://schemas.android.com/apk/res/android')
manifest=ET.parse(src/'AndroidManifest.xml');manifest.getroot().set('package','cn.garrison.terminal');manifest.write(build/'AndroidManifest.xml',encoding='utf-8',xml_declaration=True)
run(bt/exe('aapt2'),'link','-o',build/'base.apk','-I',android,'--manifest',build/'AndroidManifest.xml','--java',generated,build/'resources.zip','-A',src/'assets')
classes=build/'classes';classes.mkdir(exist_ok=True)
sources=list((src/'java').rglob('*.java'))+list(generated.rglob('*.java'))
run(jdk/'bin'/exe('javac'),'-encoding','UTF-8','--release','8','-classpath',android,'-d',classes,*sources)
with zipfile.ZipFile(build/'classes.jar','w',zipfile.ZIP_DEFLATED) as z:
    for f in classes.rglob('*.class'):z.write(f,f.relative_to(classes).as_posix())
dex=build/'dex';dex.mkdir(exist_ok=True)
run(jdk/'bin'/exe('java'),'-cp',bt/'lib/d8.jar','com.android.tools.r8.D8','--lib',android,'--min-api','26','--output',dex,build/'classes.jar')
with zipfile.ZipFile(build/'base.apk','a',zipfile.ZIP_DEFLATED) as z:
    for f in dex.glob('*.dex'):z.write(f,f.name)
run(bt/exe('zipalign'),'-f','4',build/'base.apk',build/'aligned.apk')
key=pathlib.Path(a.keystore).resolve();key.parent.mkdir(parents=True,exist_ok=True)
if not key.exists():run(jdk/'bin'/exe('keytool'),'-genkeypair','-keystore',key,'-storepass','android','-keypass','android','-alias','androiddebugkey','-dname','CN=Garrison Development,O=Local Development,C=CN','-keyalg','RSA','-keysize','2048','-validity','10000')
out=pathlib.Path(a.output).resolve();out.parent.mkdir(parents=True,exist_ok=True)
run(jdk/'bin'/exe('java'),'-jar',bt/'lib/apksigner.jar','sign','--ks',key,'--ks-pass','pass:android','--key-pass','pass:android','--ks-key-alias','androiddebugkey','--out',out,build/'aligned.apk')
run(jdk/'bin'/exe('java'),'-jar',bt/'lib/apksigner.jar','verify','--verbose',out)
run(bt/exe('aapt2'),'dump','badging',out)
print('APK:',out)
