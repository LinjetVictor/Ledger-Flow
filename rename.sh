#!/usr/bin/env bash
# Usage: ./rename.sh com.mycompany.shop shop-service
# Renames the base package and Maven artifactId for a new project.
set -euo pipefail

NEW_PKG="${1:?Usage: ./rename.sh <new.base.package> <artifact-id>}"
NEW_ARTIFACT="${2:?Usage: ./rename.sh <new.base.package> <artifact-id>}"

OLD_PKG="com.example.app"
OLD_PATH="com/example/app"
NEW_PATH="${NEW_PKG//.//}"
NEW_GROUP="${NEW_PKG%.*}"

# 1. Replace package references in Java files
find src -name "*.java" -exec sed -i.bak "s/${OLD_PKG}/${NEW_PKG}/g" {} +
find src -name "*.bak" -delete

# 2. Move package directories
for base in main test; do
  dir="src/${base}/java"
  mv "${dir}/${OLD_PATH}" "${dir}/__tmp"
  rmdir -p --ignore-fail-on-non-empty "${dir}/com/example" 2>/dev/null || true
  mkdir -p "${dir}/${NEW_PATH}"
  rmdir "${dir}/${NEW_PATH}"
  mv "${dir}/__tmp" "${dir}/${NEW_PATH}"
done

# 3. Update pom.xml and yml
sed -i.bak "s#<groupId>com.example</groupId>#<groupId>${NEW_GROUP}</groupId>#; s#<artifactId>app-template</artifactId>#<artifactId>${NEW_ARTIFACT}</artifactId>#; s#<name>app-template</name>#<name>${NEW_ARTIFACT}</name>#" pom.xml
sed -i.bak "s/app-template/${NEW_ARTIFACT}/g; s/${OLD_PKG}/${NEW_PKG}/g" src/main/resources/*.yml
rm -f pom.xml.bak src/main/resources/*.bak

echo "Done. Package: ${NEW_PKG}, artifactId: ${NEW_ARTIFACT}"
echo "Tip: rename AppApplication.java (and its class) to match your project."
