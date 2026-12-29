"""Build from a local NeoForge 21.1 server install and two unmodified mod jars."""
from pathlib import Path
import argparse, os, subprocess, zipfile, uuid, shutil, tomllib

ROOT = Path(__file__).resolve().parent
RES = ROOT/'src/main/resources'
BUILD = ROOT/'build'
NAME = 'soldragon-1.21.1-1.2.0.jar'

def dependency(mods, mod_id, version):
    matches = []
    for path in mods.glob('*.jar'):
        with zipfile.ZipFile(path) as z:
            name = 'META-INF/neoforge.mods.toml'
            if name not in z.namelist():
                continue
            data = z.read(name)
            if mod_id.encode() not in data:
                continue
            try:
                meta = tomllib.loads(data.decode('utf-8-sig',errors='replace'))
            except ValueError:
                continue
            if any(m.get('modId')==mod_id and m.get('version')==version for m in meta.get('mods',[])):
                matches.append(path)
    if len(matches) != 1:
        raise SystemExit(f'Expected one {mod_id} {version} jar in {mods}, got {matches}')
    return matches[0]

def compile_jar(src, dest, jars, resources):
    dest.parent.mkdir(parents=True,exist_ok=True)
    classes = BUILD/uuid.uuid4().hex
    classes.mkdir()
    try:
        args = ['-proc:none','--release','21','-encoding','UTF-8','-d',str(classes),
                '-classpath',os.pathsep.join(map(str,jars)),*map(str,sorted(src.rglob('*.java')))]
        argfile = classes/'args'
        argfile.write_text('\n'.join('"'+x.replace('\\','/')+'"' for x in args),encoding='utf-8')
        subprocess.run(['javac','@'+str(argfile)],check=True)
        for f in classes.rglob('*.class'):
            resources[f.relative_to(classes).as_posix()]=f.read_bytes()
        with zipfile.ZipFile(classes/'out.jar','w') as z:
            for name,data in sorted(resources.items()):
                z.writestr(zipfile.ZipInfo(name),data,compress_type=zipfile.ZIP_DEFLATED)
        (classes/'out.jar').replace(dest)
    finally:
        shutil.rmtree(classes)
    print(dest,flush=True)

def build(loader, mods):
    jars=sorted((loader/'libraries').rglob('*.jar'),
                key=lambda p:(not p.name.endswith('-server.jar'),not p.name.endswith('-srg.jar'),p.name))
    if not any(j.name.endswith('-server.jar') for j in jars):
        raise SystemExit('Pass a NeoForge server directory containing libraries/')
    deps=[dependency(mods,'solcarrot','1.16.6'),dependency(mods,'dragonsurvival','2.0.74')]
    assets={p.relative_to(RES).as_posix():p.read_bytes() for p in RES.rglob('*') if p.is_file()}
    assets['META-INF/LICENSE']=(ROOT/'LICENSE').read_bytes()
    compile_jar(ROOT/'src/main/java',BUILD/NAME,jars+deps,assets)
    return jars,deps

def arguments():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('loader',type=Path)
    parser.add_argument('mods',type=Path)
    return parser.parse_args()

if __name__=='__main__':
    args=arguments()
    build(args.loader.resolve(),args.mods.resolve())
