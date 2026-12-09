"""把 nikkor_f 的网页（尼康F卡口镜头可视化.html）里的内嵌数据抽成 Android assets。

用法：
    python tools/extract_data.py

输入：<repo>/nikkor_f/尼康F卡口镜头可视化.html   （可用 --src 覆盖）
输出：app/src/main/assets/lenses.json           （可用 --dst 覆盖）

网页里的数据是三个 JS 常量：
    const NK = [...]   386 支 Nikon / NIKKOR 自产 F 卡口镜头
    const TK = [...]   170 支第三方（适马/腾龙/图丽/蔡司/三阳…）
    const DS = [...]   32 位参与设计的设计师

脚本按括号配对截取顶层数组再 json.loads，避免正则截断嵌套数组。
"""

from __future__ import annotations

import argparse
import io
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
DEFAULT_SRC = os.path.join(ROOT, "..", "nikkor_f", "尼康F卡口镜头可视化.html")
DEFAULT_DST = os.path.join(ROOT, "app", "src", "main", "assets", "lenses.json")


def grab_array(src: str, name: str, stop_markers: list[str]) -> list:
    """Extract the top-level array literal assigned to `const <name> =`."""
    token = f"const {name} = "
    start = src.index(token) + len(token)

    end = len(src)
    for marker in stop_markers:
        pos = src.find(marker, start)
        if pos != -1:
            end = min(end, pos)
    chunk = src[start:end]

    depth = 0
    in_string = False
    escaped = False
    close_at = None
    for index, char in enumerate(chunk):
        if in_string:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == '"':
                in_string = False
            continue
        if char == '"':
            in_string = True
        elif char == "[":
            depth += 1
        elif char == "]":
            depth -= 1
            if depth == 0:
                close_at = index + 1
                break
    if close_at is None:
        raise ValueError(f"unterminated array for {name}")
    return json.loads(chunk[:close_at])


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--src", default=DEFAULT_SRC)
    parser.add_argument("--dst", default=DEFAULT_DST)
    args = parser.parse_args()

    if not os.path.isfile(args.src):
        print(f"source page not found: {args.src}", file=sys.stderr)
        return 1

    src = io.open(args.src, encoding="utf-8").read()
    nk = grab_array(src, "NK", ["const TK", "const DS"])
    tk = grab_array(src, "TK", ["const DS"])
    ds = grab_array(src, "DS", ["const GEN_ORDER"])

    os.makedirs(os.path.dirname(args.dst), exist_ok=True)
    payload = {"nk": nk, "tk": tk, "ds": ds}
    with io.open(args.dst, "w", encoding="utf-8") as handle:
        json.dump(payload, handle, ensure_ascii=False, separators=(",", ":"))

    size_kb = os.path.getsize(args.dst) / 1024
    print(f"nk={len(nk)} tk={len(tk)} ds={len(ds)} -> {args.dst} ({size_kb:.0f} KB)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
