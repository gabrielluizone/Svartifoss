"""Guided recording of real pinches. Speaks each step on this computer and stamps it in the watch's time.
Usage: session.py <watch serial> <output folder>   (--dry prints the plan and its length)"""
import subprocess as sp, sys, time, os
ADB = next((p for p in ("/usr/bin/adb", os.path.expanduser("~/android-sdk/platform-tools/adb")) if os.path.exists(p)), "adb")
# name, instruction, seconds to get ready, cue, repetitions, seconds between cues
PLAN = [
 ("rest", "Levante o pulso e fique parado.", 3, None, 1, 5),
 ("double", "Faça uma pinça dupla a cada já.", 3, "já", 8, 3.0),
 ("single", "Agora uma pinça simples, um toque só, a cada já.", 4, "já", 8, 2.5),
 ("chain", "Agora pinças duplas seguidas, sem parar, o mais rápido que você faria para pular várias músicas.", 6, "já", 1, 12),
 ("raise", "Abaixe o braço. A cada já, levante o pulso para olhar o relógio, sem pinça, e abaixe de novo.", 7, "já", 8, 4.0),
 ("raise_double", "Agora, a cada já, levante o pulso, faça uma pinça dupla e abaixe.", 5, "já", 6, 5.0),
 ("down_double", "Deixe o braço abaixado e a tela apagada. Faça uma pinça dupla a cada já, sem levantar.", 10, "já", 8, 3.5),
 ("move", "Agora mexa o braço normalmente, sem pinça: gesticule, coce a cabeça, digite.", 5, None, 1, 20),
]
PLAN2 = [
 ("double", "Levante o pulso. Faça uma pinça dupla a cada já.", 4, "já", 6, 3.0),
 ("down_double", "Deixe o braço pendurado ao lado do corpo, em pé. Faça uma pinça dupla a cada já.", 7, "já", 8, 3.5),
 ("desk_double", "Apoie o braço na mesa ou na perna. Faça uma pinça dupla a cada já.", 7, "já", 8, 3.5),
 ("typing", "Agora pegue o celular e digite uma mensagem qualquer, sem parar, até eu avisar.", 8, None, 1, 45),
 ("walk", "Agora ande pela casa normalmente, sem nenhum gesto, até eu avisar.", 5, None, 1, 40),
 ("hammer2", "Pare. A cada já, martele o ar duas vezes, como se batesse um prego.", 6, "já", 8, 4.0),
 ("twist3", "Agora, a cada já, gire o pulso três vezes, rápido, como se girasse uma maçaneta.", 6, "já", 8, 4.5),
 ("twist2", "Agora o mesmo giro, mas só duas vezes, a cada já.", 5, "já", 8, 4.0),
 ("daily", "Por fim, faça coisas do dia a dia, sem gestos: abra uma porta, beba água, coce a cabeça, arrume a roupa.", 7, None, 1, 45),
]
if "--gestures" in sys.argv: PLAN = PLAN2; sys.argv.remove("--gestures")
length = sum(p[2] + 5 + p[4]*p[5] for p in PLAN)
if "--dry" in sys.argv:
    print("about %d s" % length); sys.exit()
serial, out = sys.argv[1], sys.argv[2]; os.makedirs(out, exist_ok=True)
adb = lambda *a: sp.run([ADB, "-s", serial, *a], capture_output=True, text=True).stdout
def say(t, wait=True): sp.run(["spd-say", "-l", "pt-BR", "-r", "-5", *(["-w"] if wait else []), t])
best = None
for _ in range(7):
    a = time.time(); d = float(adb("shell", "date +%s.%N")); b = time.time()
    if best is None or b-a < best[0]: best = (b-a, d-(a+b)/2)
offset = best[1]; marks = open(f"{out}/marks.txt", "w")
print("clock offset %.3f s, uncertainty %.3f s" % (offset, best[0]/2), file=marks)
def mark(name, i): marks.write(f"{time.time()+offset:.3f} {name} {i}\n"); marks.flush()
adb("push", os.path.join(os.path.dirname(os.path.abspath(__file__)), "rec.jar"), "/data/local/tmp/rec.jar")
# Detached, so that the recording survives a Wi-Fi drop in the middle of the session.
RUN = f"rm -f /data/local/tmp/pinch.txt; CLASSPATH=/data/local/tmp/rec.jar nohup app_process / Rec /data/local/tmp/pinch.txt {int(length)+90} >/data/local/tmp/rec.log 2>&1 </dev/null &"
adb("shell", RUN)
started = time.time()
time.sleep(3)
if "A lsm6dso" not in adb("shell", "cat /data/local/tmp/rec.log"): say("O gravador não abriu."); sys.exit("recorder did not start")
say("Gravação iniciada.")
for name, text, ready, cue, reps, gap in PLAN:
    print(name, flush=True); say(text); time.sleep(ready)
    for i in range(reps):
        t = time.time(); mark(name, i)
        if cue: say(cue, wait=False)
        time.sleep(max(0, gap-(time.time()-t)))
    mark(name + "_end", 0)
say("Pronto. Terminou, obrigado."); time.sleep(max(0, started+int(length)+95-time.time()))
adb("pull", "/data/local/tmp/pinch.txt", f"{out}/pinch.txt")
open(f"{out}/events.txt", "w").write(adb("logcat", "-b", "events,main", "-d", "-v", "threadtime", "-e", "screen_toggled|Double pinch"))
print(adb("shell", "wc -l /data/local/tmp/pinch.txt"))
