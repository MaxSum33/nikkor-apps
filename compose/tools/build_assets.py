"""把网站的构建产物（pwa/*.html）转成 Android App 的 assets。

对应网站 build_pages.py 的角色：站点把数据内嵌进 HTML，App 把同样的数据拆成
按页面的 JSON，启动时按需加载。

用法：
    python tools/build_assets.py --site ../尼康F卡口镜头交接/nikkor_f

输入（默认自动探测）：
    <site>/pwa/index.html     镜头页（NK / TK / DS）
    <site>/pwa/cameras.html   相机页（DATA + 系列色 + 卡口 + ratings.json）
    <site>/pwa/acc.html       配件页（机身配件树 + 配件清单）
    <site>/pwa/manuals.html   说明书页
    <site>/pwa/more.html      更多页（评测 / 一千零一夜 / 更新日志）
    <site>/data/ratings.json  稀有度 / 可靠性 / 产量

输出：app/src/main/assets/{lenses,cameras,acc,manuals,more}.json
"""

from __future__ import annotations

import argparse
import io
import json
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
APP = os.path.dirname(HERE)
DEFAULT_OUT = os.path.join(APP, "app", "src", "main", "assets")


def grab_js(src: str, name: str) -> str:
    """截取 `const NAME = [...] / {...}` 的顶层字面量（括号配对，跳过字符串）。"""
    m = re.search(r"(?:const|let|var)\s+" + re.escape(name) + r"\s*=\s*", src)
    if not m:
        raise ValueError(f"{name} not found")
    start = m.end()
    opener = src[start]
    if opener not in "[{":
        raise ValueError(f"{name} is not a literal")
    closer = "]" if opener == "[" else "}"
    depth = 0
    in_str = False
    esc = False
    for i in range(start, len(src)):
        ch = src[i]
        if in_str:
            if esc:
                esc = False
            elif ch == "\\":
                esc = True
            elif ch == '"':
                in_str = False
            continue
        if ch == '"':
            in_str = True
        elif ch == opener:
            depth += 1
        elif ch == closer:
            depth -= 1
            if depth == 0:
                return src[start : i + 1]
    raise ValueError(f"unbalanced literal for {name}")


def js_object_to_json(chunk: str) -> dict:
    """把 `{k:"v", ...}` 这种 JS 对象字面量转成可 json.loads 的文本。"""
    quoted = re.sub(r'(?<=[\[{,]\s)([A-Za-z_$][\w$]*)\s*:', r'"\1":', chunk)
    return json.loads(quoted)


def read(path: str) -> str:
    return io.open(path, encoding="utf-8").read()


def build_lenses(site: str) -> dict:
    src = read(os.path.join(site, "pwa", "index.html"))
    return {
        "nk": json.loads(grab_js(src, "NK")),
        "tk": json.loads(grab_js(src, "TK")),
        "ds": json.loads(grab_js(src, "DS")),
    }


def build_cameras(site: str) -> dict:
    src = read(os.path.join(site, "pwa", "cameras.html"))
    data = json.loads(grab_js(src, "DATA"))
    series_order = json.loads(grab_js(src, "SERIES_ORDER"))
    series_color = js_object_to_json(grab_js(src, "SERIES_COLOR"))
    couplings = json.loads(grab_js(src, "COUPLINGS"))
    ratings_path = os.path.join(site, "data", "ratings.json")
    ratings = json.load(open(ratings_path, encoding="utf-8")) if os.path.exists(ratings_path) else {}
    return {
        "cams": data.get("cams", []),
        "third": data.get("third", []),
        "nikonos": data.get("nikonos", []),
        "ix": data.get("ix", []),
        "accs": data.get("accs", {}),
        "seriesOrder": series_order,
        "seriesColor": series_color,
        "couplings": couplings,
        "ratings": ratings,
    }


def build_acc(site: str) -> dict:
    src = read(os.path.join(site, "pwa", "acc.html"))
    data = json.loads(grab_js(src, "DATA"))
    return {
        "bodies": data.get("bodies", []),
        "accs": data.get("accs", {}),
        "parts": data.get("parts", []),
    }


def build_manuals(site: str) -> dict:
    src = read(os.path.join(site, "pwa", "manuals.html"))
    data = json.loads(grab_js(src, "DATA"))
    return {"cams": data.get("cams", []), "accs": data.get("accs", [])}


def strip_tags(html: str) -> str:
    text = re.sub(r"<[^>]+>", "", html)
    return (
        text.replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", '"')
        .replace("&#39;", "'")
        .strip()
    )


def build_more(site: str) -> dict:
    src = read(os.path.join(site, "pwa", "more.html"))
    reviews = json.loads(grab_js(src, "RV"))

    nights = []
    night_blocks = re.split(r'<div class="night">', src)[1:]
    for raw in night_blocks:
        block = raw.split('<div class="night">')[0].split("</section>")[0]
        no = re.search(r'<div class="no">(.*?)</div>', block, re.S)
        lens = re.search(r'<div class="lens">(.*?)</div>', block, re.S)
        zh = re.search(r'<div class="zh">(.*?)</div>', block, re.S)
        gd = re.search(r'<div class="gd">(.*?)</div>', block, re.S)
        url = re.search(r'<a href="([^"]+)"', block)
        nights.append(
            {
                "no": strip_tags(no.group(1)) if no else "",
                "lens": strip_tags(lens.group(1)) if lens else "",
                "zh": strip_tags(zh.group(1)) if zh else "",
                "gd": strip_tags(gd.group(1)) if gd else "",
                "url": url.group(1) if url else "",
            }
        )

    changelog = []
    log_section = src[src.index('id="tab-lg"') :] if 'id="tab-lg"' in src else ""
    for block in re.findall(r'<div class="item">(.*?)(?=<div class="item">|</div>\s*</div>\s*</section>)', log_section, re.S):
        version = re.search(r"<code>(.*?)</code>", block, re.S)
        date = re.search(r'<span class="date">(.*?)</span>', block, re.S)
        current = "tagnew" in block
        title = re.search(r"<h3>(.*?)</h3>", block, re.S)
        items = re.findall(r"<li>(.*?)</li>", block, re.S)
        changelog.append(
            {
                "version": strip_tags(version.group(1)) if version else "",
                "date": strip_tags(date.group(1)) if date else "",
                "current": current,
                "title": strip_tags(title.group(1)) if title else "",
                "items": [strip_tags(i) for i in items],
            }
        )

    return {"reviews": reviews, "nights": nights, "changelog": changelog}


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--site", required=True, help="nikkor_f 源码目录（含 pwa/ 与 data/）")
    parser.add_argument("--out", default=DEFAULT_OUT)
    args = parser.parse_args()

    site = os.path.abspath(args.site)
    if not os.path.isdir(os.path.join(site, "pwa")):
        print(f"pwa/ not found under {site}; run build_pages.py first", file=sys.stderr)
        return 1
    os.makedirs(args.out, exist_ok=True)

    payloads = {
        "lenses.json": build_lenses(site),
        "cameras.json": build_cameras(site),
        "acc.json": build_acc(site),
        "manuals.json": build_manuals(site),
        "more.json": build_more(site),
    }
    for name, payload in payloads.items():
        path = os.path.join(args.out, name)
        with io.open(path, "w", encoding="utf-8") as handle:
            json.dump(payload, handle, ensure_ascii=False, separators=(",", ":"))
        size = os.path.getsize(path) / 1024
        summary = (
            f"nk={len(payload['nk'])} tk={len(payload['tk'])} ds={len(payload['ds'])}"
            if name == "lenses.json"
            else f"cams={len(payload['cams'])} third={len(payload['third'])}"
            if name == "cameras.json"
            else f"bodies={len(payload['bodies'])} parts={len(payload['parts'])}"
            if name == "acc.json"
            else f"cams={len(payload['cams'])} accs={len(payload['accs'])}"
            if name == "manuals.json"
            else f"nights={len(payload['nights'])} logs={len(payload['changelog'])}"
        )
        print(f"{name:14s} {size:8.0f} KB  {summary}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
