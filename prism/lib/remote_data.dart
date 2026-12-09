import 'dart:convert';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:path_provider/path_provider.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// 线上数据目录（GitHub 仓库经 jsDelivr CDN）。
///
/// 上传数据到 `data/` 目录后，把下面两个占位替换成你的 GitHub 用户名和仓库名，
/// 例如 `https://cdn.jsdelivr.net/gh/maxsum/nikkor-data@main/data`。
/// 也可以构建时覆盖：`--dart-define=DATA_BASE_URL=...`
const String kRemoteDataBase = String.fromEnvironment(
  'DATA_BASE_URL',
  defaultValue:
      'https://cdn.jsdelivr.net/gh/REPLACE_OWNER/REPLACE_REPO@main/data',
);

/// 当前生效的数据版本（内置 / 远端版本号），设置页会展示。
final ValueNotifier<String> dataVersionNotifier = ValueNotifier<String>('内置');

const List<String> kDataFiles = [
  'lenses.json',
  'cameras.json',
  'acc.json',
  'manuals.json',
  'more.json',
];

/// 各文件必须存在的顶层字段，用于校验下载结果，避免坏数据覆盖缓存。
const Map<String, List<String>> kRequiredKeys = {
  'lenses.json': ['nk', 'tk', 'ds'],
  'cameras.json': ['cams', 'third', 'nikonos', 'ix'],
  'acc.json': ['bodies', 'parts'],
  'manuals.json': ['cams', 'accs'],
  'more.json': ['nights', 'changelog'],
};

class RemoteData {
  static const String _versionKey = 'dataVersion';

  static Future<Directory> _cacheDir() async {
    final directory = await getApplicationSupportDirectory();
    final cache = Directory('${directory.path}/data_cache');
    if (!await cache.exists()) {
      await cache.create(recursive: true);
    }
    return cache;
  }

  /// 读取已缓存的数据文件；没有缓存返回 null（调用方回退到内置 assets）。
  static Future<String?> cached(String name) async {
    try {
      final directory = await _cacheDir();
      final file = File('${directory.path}/$name');
      if (!await file.exists()) return null;
      final text = await file.readAsString();
      return text.isEmpty ? null : text;
    } catch (_) {
      return null;
    }
  }

  static Future<void> loadVersionLabel() async {
    final prefs = await SharedPreferences.getInstance();
    dataVersionNotifier.value = prefs.getString(_versionKey) ?? '内置';
  }

  /// 检查并同步远端数据。
  ///
  /// 返回 true 表示有更新并已写入缓存，调用方应重新加载数据。
  /// 任何异常（无网络、404、数据不合法）都静默失败，保留现有数据。
  static Future<bool> sync() async {
    HttpClient? client;
    try {
      client = HttpClient()..connectionTimeout = const Duration(seconds: 8);
      final version = await _getJson(client, '$kRemoteDataBase/version.json');
      if (version == null) return false;

      final remoteVersion = '${version['dataVersion'] ?? ''}';
      if (remoteVersion.isEmpty) return false;

      final prefs = await SharedPreferences.getInstance();
      if (prefs.getString(_versionKey) == remoteVersion) return false;

      final directory = await _cacheDir();
      final staging = <String, String>{};
      for (final name in kDataFiles) {
        final text = await _getText(client, '$kRemoteDataBase/$name');
        if (text == null) return false;
        if (!_valid(name, text)) return false;
        staging[name] = text;
      }

      for (final entry in staging.entries) {
        final target = File('${directory.path}/${entry.key}');
        final temp = File('${target.path}.tmp');
        await temp.writeAsString(entry.value, flush: true);
        await temp.rename(target.path);
      }

      await prefs.setString(_versionKey, remoteVersion);
      dataVersionNotifier.value = remoteVersion;
      return true;
    } catch (_) {
      return false;
    } finally {
      client?.close(force: true);
    }
  }

  static bool _valid(String name, String text) {
    try {
      final data = jsonDecode(text);
      if (data is! Map<String, dynamic>) return false;
      final required = kRequiredKeys[name] ?? const [];
      return required.every(data.containsKey);
    } catch (_) {
      return false;
    }
  }

  static Future<Map<String, dynamic>?> _getJson(
    HttpClient client,
    String url,
  ) async {
    final text = await _getText(client, url);
    if (text == null) return null;
    final decoded = jsonDecode(text);
    return decoded is Map<String, dynamic> ? decoded : null;
  }

  static Future<String?> _getText(HttpClient client, String url) async {
    try {
      final request = await client.getUrl(Uri.parse(url));
      request.headers.set(HttpHeaders.cacheControlHeader, 'no-cache');
      final response = await request.close().timeout(const Duration(seconds: 20));
      if (response.statusCode != HttpStatus.ok) {
        await response.drain<void>();
        return null;
      }
      final builder = StringBuffer();
      await for (final chunk in response.transform(utf8.decoder)) {
        builder.write(chunk);
      }
      return builder.toString();
    } catch (_) {
      return null;
    }
  }
}
