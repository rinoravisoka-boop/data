#!/bin/sh
cd "$(dirname "$0")" || exit 1
command -v java >/dev/null || { echo "Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net"; exit 1; }
java -cp "lib/*" provimet.main.ServerMain server.properties
