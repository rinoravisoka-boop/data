#!/bin/sh
cd "$(dirname "$0")" || exit 1
command -v javac >/dev/null || { echo "Mungon JDK 17 ose me i ri (javac)."; exit 1; }
S1=Studenti1-Serveri-Networking
S2=Studenti2-Multithreading-Logjika
S3=Studenti3-GUI-Databaza
rm -rf build && mkdir -p build/classes/provimet/db
javac --release 17 -encoding UTF-8 -d build/classes --module-path "$S3/lib/javafx-win" --add-modules javafx.controls -cp "$S1/lib/h2-2.6.260.jar" \
  $S1/src/provimet/*/*.java $S2/src/provimet/*/*.java $S3/src/provimet/*/*.java || exit 1
cp $S3/src/provimet/db/schema.sql build/classes/provimet/db/
cp -r $S3/src/provimet/gui/theme.css $S3/src/provimet/gui/fonts build/classes/provimet/gui/
jar --create --file build/provimet.jar -C build/classes . || exit 1
for s in $S1 $S2 $S3; do cp build/provimet.jar $s/lib/; done
rm -rf build
echo "U ndertua: provimet.jar u kopjua ne lib/ te secilit student."
