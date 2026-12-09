"""生成可上传到 GitHub 的数据发布目录。

用法（在 nikkor-prism 目录下）：
    python tools/make_data_release.py

产物：
    data-release/data/{lenses,cameras,acc,manuals,more}.json
    data-release/data/version.json   ← 客户端用它判断是否有新数据

把 data-release/data/ 整个上传到 GitHub 仓库的 data/ 目录即可；
客户端每次启动会拉 <DATA_BASE_URL>/version.json，版本不同才下载其余文件。
"""

from __future__ import annotations

import datetime as _dt
import io
import json
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
SOURCE = os.path.join(ROOT, "assets", "data")
TARGET = os.path.join(ROOT, "data-release", "data")

FILES = ["lenses.json", "cameras.json", "acc.json", "manuals.json", "more.json"]


def main() -> int:
    os.makedirs(TARGET, exist_ok=True)
    for name in FILES:
        source = os.path.join(SOURCE, name)
        if not os.path.isfile(source):
            print(f"missing: {source}")
            return 1
        shutil.copy2(source, os.path.join(TARGET, name))

    version = _dt.datetime.now().strftime("%Y%m%d.%H%M")
    manifest = {
        "dataVersion": version,
        "files": FILES,
        "note": "修改任何数据后重新运行本脚本，version.json 会自动带新版本号",
    }
    with io.open(os.path.join(TARGET, "version.json"), "w", encoding="utf-8") as handle:
        json.dump(manifest, handle, ensure_ascii=False, indent=1)

    print(f"data release: {TARGET}")
    print(f"dataVersion: {version}")
    print("下一步：把 data-release/data/ 里的 6 个文件上传到 GitHub 仓库的 data/ 目录")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
