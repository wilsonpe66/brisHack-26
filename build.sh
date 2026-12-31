#!/usr/bin/env bash

set -euo pipefail

cd "$(dirname "$0")" || exit 1

project_version=1.2.0-SNAPSHOT

project_dir="$(pwd)"
project_build_dir="target"
package_root="${project_build_dir}/debian-package-root"
package_file="$(find "${project_build_dir}/alien-force_${project_version}_all.deb")"

mvn clean package

rm -rf "${package_root}"
install -Dm0644 deb/control "${package_root}/DEBIAN/control"
install -Dm0644 target/alien-force.jar \
    "${package_root}/usr/share/alien-force/alien-force.jar"
install -Dm0755 deb/launcher.sh "${package_root}/usr/bin/alien-force"
install -Dm0644 deb/alien-force.desktop \
    "${package_root}/usr/share/applications/alien-force.desktop"
install -Dm0644 deb/alien-force.png \
    "${package_root}/usr/share/icons/hicolor/256x256/apps/alien-force.png"
find "${package_root}" -type d -exec chmod 0755 {} +

dpkg-deb --root-owner-group --build "${package_root}" "${package_file}"
echo "Built ${package_file}"
