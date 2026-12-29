"""Run disposable local integration tests. Never run the test jar on a real server."""
from build import *
import sys

def run(test, launch, name):
    marker=test/'passed'
    marker.unlink(missing_ok=True)
    log=test/(name+'.log')
    with log.open('w') as stream:
        p=subprocess.Popen(['java','-Xms1G','-Xmx6G','@'+launch,'nogui'],cwd=test,stdin=subprocess.PIPE,
                           stdout=stream,stderr=subprocess.STDOUT)
        try:
            for _ in range(150):
                try:
                    p.wait(timeout=2)
                    break
                except subprocess.TimeoutExpired:
                    text=log.read_text(errors='replace')
                    if 'Stuck Thread Watcher' in text and 'All dimensions are saved' in text:
                        break
            else:
                raise TimeoutError(log)
        finally:
            if p.poll() is None:
                p.terminate()
                p.wait()
    text=log.read_text(errors='replace')
    for line in text.splitlines():
        if 'CHECK ' in line: print(line,flush=True)
    if not marker.exists() or 'All dimensions are saved' not in text:
        raise SystemExit(f'Failed, see {log}')

if __name__=='__main__':
    args=arguments()
    loader=args.loader.resolve()
    mods=args.mods.resolve()
    jars,deps=build(loader,mods)
    test=BUILD/('test-'+uuid.uuid4().hex[:8])
    test.mkdir()
    print(test,flush=True)
    if 'eula=true' not in (loader/'eula.txt').read_text().splitlines():
        raise SystemExit('Use an existing, EULA-accepted NeoForge server installation')
    shutil.copyfile(loader/'eula.txt',test/'eula.txt')
    shutil.copytree(loader/'libraries',test/'libraries')
    launch=next((test/'libraries/net/neoforged/neoforge').glob('21.1.*/'+('win' if os.name=='nt' else 'unix')+'_args.txt'))
    launch=launch.relative_to(test).as_posix()
    (test/'mods').mkdir()
    for jar in [*deps,BUILD/NAME,*mods.glob('geckolib-*.jar')]:
        shutil.copyfile(jar,test/'mods'/jar.name)
    compile_jar(ROOT/'test',test/'mods/check.jar',jars+deps+[BUILD/NAME],{'META-INF/neoforge.mods.toml':b'''modLoader="javafml"
loaderVersion="[4,)"
license="MIT"
[[mods]]
modId="soldragontest"
version="1.2.0"
displayName="Dragon Edition verification"
'''})
    (test/'.soldragon-test').touch()
    (test/'server.properties').write_text('''server-ip=127.0.0.1
server-port=25589
white-list=true
online-mode=true
enable-query=false
enable-rcon=false
level-type=minecraft:flat
generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:grass_block","height":2}],"biome":"minecraft:plains"}
generate-structures=false
level-seed=174004
view-distance=3
simulation-distance=3
''')
    (test/'config').mkdir(exist_ok=True)
    rules=test/'config/soldragon-server.toml'
    rules.write_text('\n'.join(['overrides = [',
        '  "dragonsurvival:cave_dragon | diet | 2,4,6,8,10",',
        '  "dragonsurvival:forest_dragon | shared | 1,3,7,11,17",',
        '  "dragonsurvival:sea_dragon | diet | 1,2,4,6,9"',
        ']']))
    run(test,launch,'first')
    (test/'restart').touch()
    run(test,launch,'second')
    (test/'defaults').touch()
    rules.unlink()
    run(test,launch,'defaults')
    assert tomllib.loads(rules.read_text())['overrides']==[]
    assert tomllib.loads(rules.read_text())['weights']==[]
    (test/'defaults').unlink()
    (test/'weighted').touch()
    rules.write_text('''overrides = [
    "dragonsurvival:cave_dragon | diet | 2,4,7,10 | 1,2,4,8 | 6",
    "dragonsurvival:forest_dragon | shared | 2,4,6 | 3",
    "dragonsurvival:sea_dragon | diet | 2,4 | 2,4"
]
weights = [
    "dragonsurvival:cave_dragon | 8 | minecraft:charcoal",
    "dragonsurvival:forest_dragon | 2 | *",
    "dragonsurvival:forest_dragon | 4 | minecraft:apple",
    "dragonsurvival:sea_dragon | 0 | minecraft:cod",
    "dragonsurvival:sea_dragon | 3 | minecraft:kelp"
]
''')
    run(test,launch,'weighted')
    (test/'weighted-restart').touch()
    run(test,launch,'weighted-restart')
    (test/'thirty').touch()
    targets=','.join(map(str,range(7,37)))
    rules.write_text(f'overrides = ["dragonsurvival:cave_dragon | diet | {targets} | 1 | 30"]\n'
                     'weights = ["dragonsurvival:cave_dragon | 3 | *"]\n')
    run(test,launch,'thirty')
    (test/'thirty').unlink()
    (test/'example').touch()
    shutil.copyfile(ROOT/'examples/soldragon-server.toml',rules)
    run(test,launch,'example')
    print('PASS')
