import 'package:flutter/foundation.dart';

/// 跨页跳转的一次性请求：设置后由目标页消费并清空。
class AppNav {
  static final ValueNotifier<String?> openCamera = ValueNotifier<String?>(null);
  static final ValueNotifier<String?> openDesigner = ValueNotifier<String?>(null);
  static final ValueNotifier<String?> openLens = ValueNotifier<String?>(null);
}
