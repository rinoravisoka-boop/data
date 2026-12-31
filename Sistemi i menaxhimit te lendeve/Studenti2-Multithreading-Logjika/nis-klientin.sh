#!/bin/sh
# Klienti JavaFX ne Mac/Linux. Heren e pare shkarkon JavaFX per kete sistem (rreth 8 MB), pastaj punon pa internet.
cd "$(dirname "$0")" || exit 1
command -v java >/dev/null || { echo "Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net"; exit 1; }
case "$(uname -s)-$(uname -m)" in
  Darwin-arm64) OS=mac-aarch64 ;;
  Darwin-*) OS=mac ;;
  Linux-aarch64) OS=linux-aarch64 ;;
  *) OS=linux ;;
esac
VERSION=21.0.5
FX="lib/javafx-$OS"
mkdir -p "$FX"
for m in base graphics controls; do
  JAR="javafx-$m-$VERSION-$OS.jar"
  [ -f "$FX/$JAR" ] && continue
  echo "Po shkarkohet $JAR ..."
  # Emri i perkohshem e pengon nje shkarkim te nderprere te duket si i plote.
  TRY=1
  until curl -fsSL -o lib/shkarkim.tmp "https://repo1.maven.org/maven2/org/openjfx/javafx-$m/$VERSION/$JAR"; do
    [ $TRY -ge 5 ] && { echo "Shkarkimi deshtoi. Kontrollo internetin dhe provo perseri."; exit 1; }
    TRY=$((TRY + 1))
    sleep 3
  done
  mv lib/shkarkim.tmp "$FX/$JAR"
done
java --module-path "$FX" --add-modules javafx.controls -cp "lib/*" provimet.gui.ClientMain "$@"
