#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
commit=0b0945efb1b36f261752efa123239ebd96418c1c
mkdir -p build
if ! git -C build/lunera.git rev-parse --is-bare-repository >/dev/null 2>&1; then
    git init -q --bare build/lunera.git
fi
if ! git -C build/lunera.git cat-file -e "$commit^{commit}" 2>/dev/null; then
    git -C build/lunera.git fetch --depth=1 https://github.com/Grimmoir-Organization/Lunera.git "$commit"
fi
test "$(git -C build/lunera.git rev-parse "$commit^{tree}")" = 841702d8c2123cd1db8b5a053e4db8ee769e8050
if [ -e build/source ];then echo 'Move build/source before preparing another checkout.' >&2;exit 1;fi
stage=$(mktemp -d build/tmp.XXXXXXXX)
trap 'rm -rf "$stage"' EXIT
git -C build/lunera.git archive "$commit" | tar xf - -C "$stage"
git -C "$stage" init -q
git -C "$stage" apply --check "$PWD/lite.patch"
git -C "$stage" apply "$PWD/lite.patch"
mv "$stage" build/source
