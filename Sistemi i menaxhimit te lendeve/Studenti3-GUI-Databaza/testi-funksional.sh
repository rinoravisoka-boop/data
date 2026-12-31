#!/bin/sh
cd "$(dirname "$0")" || exit 1
command -v java >/dev/null || { echo "Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net"; exit 1; }
IP=$1
if [ -z "$IP" ]; then printf "Shkruaj IP e serverit (Enter = localhost): "; read -r IP; fi
IP=${IP:-localhost}
java -cp "lib/*" provimet.app.FunctionalTest "$IP"
