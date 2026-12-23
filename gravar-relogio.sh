#!/usr/bin/env bash
# Grava a tela do Wear OS no computador, sem instalar um app no relógio.
[ -n "${BASH_VERSION:-}" ] || exec bash "$0" "$@"
set -u

ajuda() {
    cat <<'FIM'
Uso: ./gravar-relogio.sh [--sem-janela] [IP:PORTA ou serial ADB]

Sem argumentos, procura o relógio conectado e oferece conexão ou pareamento.
Na primeira vez, ative a depuração ADB e a depuração sem fio no relógio.
Use a mesma rede Wi-Fi do computador. Digite P para parear com um código.
Para conectar, use a porta da tela principal de depuração sem fio.

Enter inicia a gravação. Enter no terminal, Ctrl+C ou fechar a prévia encerra.
O MP4 sem áudio fica em ~/Videos/Svartifoss. Para escolher outra pasta,
execute GRAVACOES="$HOME/Minha pasta" ./gravar-relogio.sh
FIM
}

falhar() { printf 'Erro: %s\n' "$*" >&2; exit 1; }

destino=${GRAVACOES:-"$HOME/Videos/Svartifoss"}
serial=''
janela=(--window-title="Svartifoss • Gravando o relógio" --no-clipboard-autosync)
for argumento in "$@"; do
    case "$argumento" in
        -h|--help|--ajuda) ajuda; exit 0 ;;
        --sem-janela) janela=(--no-window --no-control) ;;
        -*) falhar "Opção desconhecida. Consulte --ajuda." ;;
        *) [[ -z "$serial" ]] || falhar "Informe só um relógio."
           serial=$argumento ;;
    esac
done

for programa in adb scrcpy ffprobe timeout; do
    command -v "$programa" >/dev/null || falhar "Falta $programa. Instale adb, scrcpy e ffmpeg."
done
adb start-server || falhar "Não consegui iniciar o ADB."

eh_relogio() {
    [[ $(timeout 6 adb -s "$1" shell -n pm has-feature android.hardware.type.watch 2>/dev/null | tr -d '\r') == true ]]
}

# Nunca deixar o scrcpy escolher automaticamente entre o celular e o relógio.
if [[ -z "$serial" ]]; then
    relogios=()
    declare -A vistos=()
    while read -r id estado _; do
        [[ "$estado" == device && "$id" != emulator-* ]] || continue
        eh_relogio "$id" || continue
        # O mesmo relógio pode aparecer pelo IP e pela descoberta automática.
        chave=$(adb -s "$id" shell -n getprop ro.serialno 2>/dev/null | tr -d '\r')
        if [[ -z "$chave" || "$chave" == unknown ]]; then chave=$id; fi
        [[ -z ${vistos[$chave]:-} ]] || continue
        vistos[$chave]=1
        relogios+=("$id")
    done < <(adb devices)
    if (( ${#relogios[@]} == 1 )); then
        serial=${relogios[0]}
    elif (( ${#relogios[@]} > 1 )); then
        PS3="Escolha o número do relógio: "
        select serial in "${relogios[@]}"; do
            [[ -n "$serial" ]] && break
        done
    fi
fi

while true; do
    if [[ -z "$serial" ]]; then
        printf '\nNo relógio, abra Opções do desenvolvedor → Depuração sem fio.\n'
        read -rp 'IP:porta para conectar, P para parear ou Q para sair: ' serial || exit 0
        case "$serial" in
            q|Q) exit 0 ;;
            p|P)
                echo 'Abra “Parear dispositivo com código” no relógio.'
                read -rp 'IP:porta exibido junto ao código: ' endereco || exit 0
                serial=''
                if [[ ! "$endereco" =~ ^[^[:space:]-][^[:space:]]*:[0-9]+$ ]]; then
                    echo 'Informe o IP e a porta juntos, por exemplo 192.168.1.20:34567.'
                    continue
                fi
                adb pair "$endereco" || continue
                echo 'Volte à tela anterior e use a porta de conexão, que é diferente.'
                continue ;;
            ''|-*) serial=''; continue ;;
        esac
    fi
    if [[ "$serial" == *:* && $(adb -s "$serial" get-state 2>/dev/null) != device ]]; then
        timeout 12 adb connect "$serial" || echo 'Não foi possível conectar.'
    fi
    if eh_relogio "$serial"; then break; fi
    echo 'Não encontrei um relógio Wear OS autorizado nesse endereço. Confira o Wi-Fi e a porta.'
    serial=''
done

modelo=$(adb -s "$serial" shell -n getprop ro.product.model | tr -d '\r')
printf '\nRelógio selecionado: %s (%s)\n' "$modelo" "$serial"
mkdir -p -- "$destino" || falhar "Não consegui criar $destino."

parar_gravacao() {
    kill -TERM "$gravador" 2>/dev/null || true
}

while true; do
    read -rp 'Prepare a tela do relógio. Enter para gravar ou Q para sair: ' resposta || exit 0
    [[ "$resposta" == [Qq] ]] && exit 0
    arquivo="$destino/Svartifoss-$(date +%Y-%m-%d_%H-%M-%S).mp4"
    [[ ! -e "$arquivo" ]] || falhar "O arquivo já existe. Tente novamente em um segundo."
    printf 'Iniciando a gravação. Para salvar, pressione Enter neste terminal ou Ctrl+C.\n'

    scrcpy --serial="$serial" --no-audio --max-fps=30 --verbosity=error \
        "${janela[@]}" --record="$arquivo" &
    gravador=$!
    trap parar_gravacao INT TERM HUP
    while kill -0 "$gravador" 2>/dev/null; do
        if read -rt 0.4; then
            parar_gravacao
            break
        elif [[ $? == 1 ]]; then
            break
        fi
    done
    wait "$gravador"
    resultado=$?
    trap - INT TERM HUP

    if [[ ! -s "$arquivo" ]] || [[ $(ffprobe -v error -select_streams v:0 \
        -show_entries stream=codec_type -of csv=p=0 "$arquivo") != video ]]; then
        falhar "Não obtive um MP4 válido. Confira a conexão e tente de novo."
    fi
    (( resultado == 0 )) || echo 'A gravação foi interrompida. Confira o trecho salvo.'
    printf '\nVídeo salvo em %s\n' "$arquivo"
    read -rp 'Gravar mais um? [s/N] ' resposta || exit 0
    [[ "$resposta" == [Ss] ]] || exit 0
done
