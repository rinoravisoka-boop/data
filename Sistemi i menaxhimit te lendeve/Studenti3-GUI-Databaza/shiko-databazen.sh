#!/bin/sh
cd "$(dirname "$0")" || exit 1
command -v java >/dev/null || { echo "Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net"; exit 1; }
java -cp "lib/h2-2.6.260.jar" org.h2.tools.Console -url "jdbc:h2:file:./data/provimet;IFEXISTS=TRUE" -user provimet -password fshmn2026
