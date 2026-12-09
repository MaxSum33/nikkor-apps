import 'package:flutter/widgets.dart';
import 'package:prism_ui/prism_ui.dart' as p;

import 'data.dart';
import 'nav.dart';
import 'remote_data.dart';
import 'settings.dart';
import 'ui.dart';
import 'version.dart';

/* ------------------------------------------------------------------ 相机 */

class CameraPage extends StatefulWidget {
  const CameraPage({
    super.key,
    required this.data,
    required this.actions,
    this.focusModel,
  });

  final AppData data;
  final List<Widget> actions;
  final String? focusModel;

  @override
  State<CameraPage> createState() => _CameraPageState();
}

class _CameraPageState extends State<CameraPage> {
  int _tab = 0;
  String? _handledFocus;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _focusPending());
  }

  @override
  void didUpdateWidget(covariant CameraPage oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.focusModel != oldWidget.focusModel) {
      WidgetsBinding.instance.addPostFrameCallback((_) => _focusPending());
    }
  }

  void _focusPending() {
    final model = widget.focusModel;
    if (model == null || model == _handledFocus || !mounted) return;
    final match = widget.data.cameras.where((cam) => cam.model == model).toList();
    if (match.isEmpty) return;
    _handledFocus = model;
    _openDetail(match.first);
  }

  String _query = '';
  Set<String> _series = {};
  String _sortKey = '推出';
  bool _desc = false;

  List<Camera> get _visible {
    final needle = _query.trim().toLowerCase();
    final list = widget.data.cameras.where((cam) {
      if (_series.isNotEmpty && !_series.contains(cam.series)) return false;
      if (needle.isEmpty) return true;
      return [cam.model, cam.series, cam.type, cam.coupling, cam.nick, cam.note]
          .join(' ')
          .toLowerCase()
          .contains(needle);
    }).toList();
    final comparator = switch (_sortKey) {
      '推出' => (Camera a, Camera b) => (a.startYear ?? 9999).compareTo(b.startYear ?? 9999),
      '系列' => (Camera a, Camera b) => a.series.compareTo(b.series),
      _ => (Camera a, Camera b) => a.model.toLowerCase().compareTo(b.model.toLowerCase()),
    };
    list.sort(comparator);
    return _desc ? list.reversed.toList() : list;
  }

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    const tabNames = ['机身表', '时间线', '可靠性', '副厂'];
    return PageFrame(
      title: '尼康 F 卡口机身全表',
      subtitle: '${_visible.length} / ${widget.data.cameras.length} 台 · ${tabNames[_tab]} · 按发布时间排序',
      actions: widget.actions,
      extra: _series.isEmpty
          ? null
          : Wrap(
              spacing: 6,
              runSpacing: 4,
              children: [
                for (final series in _series)
                  p.Chip(
                    label: series,
                    selected: true,
                    onDeleted: () => setState(() => _series = {..._series}..remove(series)),
                  ),
              ],
            ),
      child: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 6),
            child: p.SearchField(
              hintText: '搜索机身型号 / 系列 / 外号',
              onChanged: (value) => setState(() => _query = value),
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<int>(
              segments: const [(0, '机身表'), (1, '时间线'), (2, '可靠性'), (3, '副厂')],
              value: _tab,
              onChanged: (value) => setState(() => _tab = value),
            ),
          ),
          if (_tab <= 1)
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 4),
              child: Row(
                children: [
                  p.Card(
                    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
                    onPressed: _openFilter,
                    child: Text(
                      _series.isEmpty ? '筛选' : '筛选 · ${_series.length}',
                      style: const TextStyle(fontSize: 12.5),
                    ),
                  ),
                  const SizedBox(width: 8),
                  p.Card(
                    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
                    onPressed: _openSort,
                    child: Text('$_sortKey ↑', style: const TextStyle(fontSize: 12.5)),
                  ),
                  const Spacer(),
                  Text(
                    '${_visible.length} / ${widget.data.cameras.length} 台',
                    style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
                  ),
                ],
              ),
            ),
          Expanded(
            child: switch (_tab) {
              0 => _cameraList(),
              1 => _timeline(),
              2 => _reliability(),
              _ => _other(),
            },
          ),
        ],
      ),
    );
  }

  Widget _cameraList() {
    final scheme = p.ColorScheme.of(context);
    final list = _visible;
    if (list.isEmpty) {
      return EmptyState(
        message: '没有符合条件的机身。',
        actions: [
          p.FilledButton(
            onPressed: () => setState(() {
              _query = '';
              _series = {};
            }),
            child: const Text('清空搜索与筛选'),
          ),
        ],
      );
    }
    final entries = <Object>[];
    String? currentSeries;
    for (final cam in list) {
      if (cam.series != currentSeries) {
        currentSeries = cam.series;
        entries.add(currentSeries);
      }
      entries.add(cam);
    }
    return ListView.builder(
      padding: EdgeInsets.only(top: 4, bottom: dockInset(context)),
      itemCount: entries.length,
      itemBuilder: (context, index) {
        final entry = entries[index];
        if (entry is String) {
          return Padding(
            padding: const EdgeInsets.fromLTRB(20, 12, 20, 6),
            child: Row(
              children: [
                Container(
                  width: 8,
                  height: 8,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: Color(colorOfSeries(widget.data.seriesColor[entry])),
                  ),
                ),
                const SizedBox(width: 6),
                Text(
                  '$entry · ${list.where((c) => c.series == entry).length} 台',
                  style: TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                    letterSpacing: 0.4,
                    color: scheme.onSurfaceVariant,
                  ),
                ),
              ],
            ),
          );
        }
        final cam = entry as Camera;
        return FadeInRow(
          index: index,
          child: ListRowCard(
            onPressed: () => _openDetail(cam),
            title: Row(
              children: [
                Container(
                  width: 8,
                  height: 8,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: Color(colorOfSeries(widget.data.seriesColor[cam.series])),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    cam.model,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w600),
                  ),
                ),
                Text(
                  cam.years,
                  style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
                ),
              ],
            ),
            subtitle: Padding(
              padding: const EdgeInsets.only(top: 3),
              child: Wrap(
                spacing: 6,
                runSpacing: 3,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  DotTag(text: cam.series),
                  DotTag(text: cam.type),
                  DotTag(text: cam.coupling),
                  if (cam.nick.isNotEmpty && !['无', '—'].contains(cam.nick))
                    Text(cam.nick, style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant)),
                ],
              ),
            ),
          ),
        );
      },
    );
  }

  Widget _timeline() {
    final scheme = p.ColorScheme.of(context);
    const minYear = 1959;
    const maxYear = 2020;
    // 时间线固定按发布时间（start）升序，与表格页的排序互不影响。
    final list = [..._visible]
      ..sort((a, b) => (a.startYear ?? 9999).compareTo(b.startYear ?? 9999));
    return ListView.builder(
      padding: EdgeInsets.fromLTRB(16, 6, 16, dockInset(context)),
      itemCount: list.length + 1,
      itemBuilder: (context, index) {
        if (index == 0) {
          return Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                '按发布时间排序 · 横条长度表示在产年份（$minYear–$maxYear）',
                style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
              ),
              const SizedBox(height: 8),
              Text(
                '颜色 = 机身系列',
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 0.6,
                  color: scheme.onSurfaceVariant,
                ),
              ),
              const SizedBox(height: 6),
              Wrap(
                spacing: 12,
                runSpacing: 6,
                children: [
                  for (final series in widget.data.seriesOrder)
                    Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Container(
                          width: 9,
                          height: 9,
                          decoration: BoxDecoration(
                            shape: BoxShape.circle,
                            color: Color(colorOfSeries(widget.data.seriesColor[series])),
                          ),
                        ),
                        const SizedBox(width: 5),
                        Text(
                          series,
                          style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
                        ),
                      ],
                    ),
                ],
              ),
              const SizedBox(height: 12),
            ],
          );
        }
        final cam = list[index - 1];
        final start = (cam.startYear ?? minYear).clamp(minYear, maxYear);
        final end = (yearOf(cam.end) ?? maxYear).clamp(start, maxYear);
        final color = Color(colorOfSeries(widget.data.seriesColor[cam.series]));
        return Padding(
          padding: const EdgeInsets.symmetric(vertical: 5),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Container(
                    width: 7,
                    height: 7,
                    decoration: BoxDecoration(shape: BoxShape.circle, color: color),
                  ),
                  const SizedBox(width: 5),
                  Expanded(
                    child: Text(
                      cam.model,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontSize: 11.5),
                    ),
                  ),
                  Text(
                    '$start–$end',
                    style: TextStyle(fontSize: 10, color: scheme.onSurfaceVariant),
                  ),
                ],
              ),
              const SizedBox(height: 3),
              LayoutBuilder(
                builder: (context, constraints) {
                  final span = (maxYear - minYear).toDouble();
                  final left = (start - minYear) / span * constraints.maxWidth;
                  final width =
                      ((end - start + 1) / span * constraints.maxWidth).clamp(3.0, constraints.maxWidth);
                  return Stack(
                    children: [
                      Container(
                        height: 6,
                        decoration: BoxDecoration(
                          color: scheme.outlineVariant,
                          borderRadius: BorderRadius.circular(3),
                        ),
                      ),
                      Positioned(
                        left: left,
                        child: Container(
                          height: 6,
                          width: width,
                          decoration: BoxDecoration(
                            color: color,
                            borderRadius: BorderRadius.circular(3),
                          ),
                        ),
                      ),
                    ],
                  );
                },
              ),
            ],
          ),
        );
      },
    );
  }

  Widget _reliability() {
    final list = [...widget.data.cameras]
      ..sort((a, b) => b.reliability != a.reliability
          ? b.reliability.compareTo(a.reliability)
          : b.rarity.compareTo(a.rarity));
    final scheme = p.ColorScheme.of(context);
    return ListView.builder(
      padding: EdgeInsets.only(top: 4, bottom: dockInset(context)),
      itemCount: list.length,
      itemBuilder: (context, index) {
        final cam = list[index];
        return ListRowCard(
          onPressed: () => _openDetail(cam),
          title: Text(cam.model, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
          subtitle: Text(
            '可靠 ${stars(cam.reliability)}   稀有 ${stars(cam.rarity)}',
            style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
          ),
          trailing: Text(cam.production, style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant)),
        );
      },
    );
  }

  Widget _other() {
    final scheme = p.ColorScheme.of(context);
    final third = [...widget.data.thirdCameras]
      ..sort((a, b) => (yearOf(a.start) ?? 9999).compareTo(yearOf(b.start) ?? 9999));
    final nikonos = [...widget.data.nikonos]
      ..sort((a, b) => (yearOf(a.start) ?? 9999).compareTo(yearOf(b.start) ?? 9999));
    final ix = [...widget.data.ix]
      ..sort((a, b) => (yearOf(a.start) ?? 9999).compareTo(yearOf(b.start) ?? 9999));
    Widget section(String title, List<Widget> rows) => Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        SectionTitle(title),
        ...rows,
      ],
    );
    Widget row(String title, String subtitle, VoidCallback? onTap) => ListRowCard(
      onPressed: onTap,
      title: Text(title, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
      subtitle: Text(subtitle, style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant)),
    );
    return ListView(
      padding: EdgeInsets.only(bottom: dockInset(context)),
      children: [
        section('副厂 F 卡口机身 · ${widget.data.thirdCameras.length} 台', [
          for (final cam in third)
            row('${cam.brand} ${cam.model}', '${cam.start}–${cam.end} · ${cam.mp}', null),
        ]),
        section('尼康水下机身 · ${widget.data.nikonos.length} 台', [
          for (final cam in nikonos)
            row(cam.model, '${cam.start}–${cam.end} · ${cam.depth} · ${cam.lens}', null),
        ]),
        section('IX（APS）系统 · ${widget.data.ix.length} 台', [
          for (final cam in ix)
            row(cam.model, '${cam.start}–${cam.end} · ${cam.frame} · ${cam.lens}', null),
        ]),
      ],
    );
  }

  Future<void> _openAccessory(BuildContext context, Map<String, dynamic> item) async {
    final scheme = p.ColorScheme.of(context);
    final part = widget.data.accParts.where((candidate) => candidate.name == '${item['name']}').firstOrNull;
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SheetBody(
        title: '${item['name']}',
        subtitle: '${item['type']}',
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if ('${item['note'] ?? ''}'.isNotEmpty)
              Text('${item['note']}', style: TextStyle(fontSize: 12.5, color: scheme.onSurface)),
            if (part != null && part.models.isNotEmpty) ...[
              const SectionTitle('适用机型'),
              for (final model in part.models)
                Padding(
                  padding: const EdgeInsets.symmetric(vertical: 3),
                  child: GestureDetector(
                    onTap: () {
                      Navigator.of(sheetContext).maybePop();
                      AppNav.openCamera.value = model;
                    },
                    child: Row(
                      children: [
                        Expanded(child: Text(model, style: TextStyle(fontSize: 12, color: scheme.primary))),
                        Text('›', style: TextStyle(fontSize: 13, color: scheme.onSurfaceVariant)),
                      ],
                    ),
                  ),
                ),
            ],
          ],
        ),
      ),
    );
  }

  Future<void> _openFilter() async {
    final result = await p.showSheet<Set<String>>(
      context: context,
      builder: (sheetContext) => _SeriesFilterSheet(
        order: widget.data.seriesOrder,
        initial: _series,
      ),
    );
    if (result != null) setState(() => _series = result);
  }

  Future<void> _openSort() async {
    const keys = ['推出', '型号', '系列'];
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SheetBody(
        title: '排序',
        child: Column(
          children: [
            for (final key in keys)
              Padding(
                padding: const EdgeInsets.only(bottom: 6),
                child: p.Card(
                  onPressed: () {
                    setState(() {
                      if (_sortKey == key) {
                        _desc = !_desc;
                      } else {
                        _sortKey = key;
                        _desc = false;
                      }
                    });
                    Navigator.of(sheetContext).maybePop();
                  },
                  child: p.ListRow(
                    title: Text(key),
                    trailing: _sortKey == key ? Text(_desc ? '↓' : '↑') : null,
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }

  Future<void> _openDetail(Camera cam) async {
    final scheme = p.ColorScheme.of(context);
    final accessories = widget.data.bodyAccessories[cam.model] ?? const [];
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SheetBody(
        title: cam.model,
        subtitle: [cam.series, cam.type, cam.years, cam.nick].where((v) => v.isNotEmpty).join(' · '),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            KvRow(label: '推出 / 停产', value: cam.years),
            KvRow(label: '卡口耦合', value: cam.coupling),
            KvRow(label: '快门', value: cam.shutter),
            KvRow(label: '快门类型', value: cam.shType),
            KvRow(label: '曝光模式', value: cam.modes),
            KvRow(label: 'ISO', value: cam.iso),
            KvRow(label: '测光', value: cam.meter),
            KvRow(label: '曝光补偿', value: cam.comp),
            KvRow(label: '取景显示', value: cam.disp),
            KvRow(label: '闪光同步', value: cam.sync),
            KvRow(label: '电源', value: cam.power),
            if (cam.battery.isNotEmpty) KvRow(label: '电池', value: cam.battery),
            if (cam.mp != '—' && cam.mp.isNotEmpty) KvRow(label: '像素', value: cam.mp),
            if (cam.sensor != '—' && cam.sensor.isNotEmpty) KvRow(label: '传感器', value: cam.sensor),
            if (cam.processor.isNotEmpty) KvRow(label: '处理器', value: cam.processor),
            if (cam.compat.isNotEmpty) KvRow(label: '镜头兼容', value: cam.compat),
            if (cam.production.isNotEmpty) KvRow(label: '产量', value: cam.production),
            KvRow(label: '罕见度', value: stars(cam.rarity)),
            KvRow(label: '可靠性', value: stars(cam.reliability)),
            if (cam.note.isNotEmpty) KvRow(label: '备注', value: cam.note),
            if (cam.variants.isNotEmpty) ...[
              SectionTitle('子型号 · ${cam.variants.length}'),
              for (final variant in cam.variants)
                Padding(
                  padding: const EdgeInsets.symmetric(vertical: 4),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Text('${variant['model']}', style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
                          const SizedBox(width: 6),
                          Text(
                            '${variant['start']}–${variant['end']}',
                            style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
                          ),
                        ],
                      ),
                      Text('${variant['note'] ?? ''}', style: const TextStyle(fontSize: 11.5)),
                    ],
                  ),
                ),
            ],
            if (cam.mounts.isNotEmpty) ...[
              const SectionTitle('卡口兼容矩阵'),
              for (final mount in cam.mounts)
                Padding(
                  padding: const EdgeInsets.symmetric(vertical: 3),
                  child: Row(
                    children: [
                      SizedBox(width: 64, child: Text('${mount['k']}', style: const TextStyle(fontSize: 11))),
                      SizedBox(
                        width: 48,
                        child: Text(
                          '${mount['s']}',
                          style: TextStyle(
                            fontSize: 11,
                            color: '${mount['s']}' == '完全'
                                ? const Color(0xFF1F7A42)
                                : '${mount['s']}' == '不支持'
                                    ? const Color(0xFFD14343)
                                    : const Color(0xFF8A6D00),
                          ),
                        ),
                      ),
                      Expanded(
                        child: Text(
                          '${mount['note'] ?? ''}',
                          style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
                        ),
                      ),
                    ],
                  ),
                ),
            ],
            if (cam.issues.isNotEmpty) ...[
              const SectionTitle('已知问题'),
              for (final issue in cam.issues)
                Padding(
                  padding: const EdgeInsets.symmetric(vertical: 2),
                  child: Text('· $issue', style: const TextStyle(fontSize: 12)),
                ),
            ],
            if (accessories.isNotEmpty) ...[
              SectionTitle('原厂配件 · ${accessories.length} 件'),
              for (final item in accessories.take(8))
                GestureDetector(
                  onTap: () => _openAccessory(sheetContext, item),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(vertical: 3),
                    child: Row(
                      children: [
                        DotTag(text: '${item['type']}'),
                        const SizedBox(width: 6),
                        Expanded(child: Text('${item['name']}', style: const TextStyle(fontSize: 11.5))),
                        Text('›', style: TextStyle(fontSize: 13, color: scheme.onSurfaceVariant)),
                      ],
                    ),
                  ),
                ),
            ],
            if (cam.manual.isNotEmpty)
              GestureDetector(
                onTap: () => openUrl(cam.manual),
                child: Padding(
                  padding: const EdgeInsets.only(top: 10),
                  child: Text('查看说明书 →', style: TextStyle(fontSize: 12.5, color: scheme.primary)),
                ),
              ),
            if (cam.review.isNotEmpty)
              GestureDetector(
                onTap: () => openUrl(cam.review),
                child: Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text('查看独立评测 →', style: TextStyle(fontSize: 12.5, color: scheme.primary)),
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class _SeriesFilterSheet extends StatefulWidget {
  const _SeriesFilterSheet({required this.order, required this.initial});

  final List<String> order;
  final Set<String> initial;

  @override
  State<_SeriesFilterSheet> createState() => _SeriesFilterSheetState();
}

class _SeriesFilterSheetState extends State<_SeriesFilterSheet> {
  late Set<String> _draft = {...widget.initial};

  @override
  Widget build(BuildContext context) {
    return SheetBody(
      title: '筛选系列',
      child: Column(
        children: [
          Wrap(
            spacing: 6,
            runSpacing: 6,
            children: [
              for (final series in widget.order)
                p.Chip(
                  label: series,
                  selected: _draft.contains(series),
                  onPressed: () => setState(() {
                    if (_draft.contains(series)) {
                      _draft.remove(series);
                    } else {
                      _draft.add(series);
                    }
                  }),
                ),
            ],
          ),
          const SizedBox(height: 14),
          Row(
            children: [
              Expanded(
                child: p.OutlinedButton(
                  onPressed: () => setState(() => _draft = {}),
                  child: const Text('重置'),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: p.FilledButton(
                  onPressed: () => Navigator.of(context).pop(_draft),
                  child: const Text('应用'),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

/* ------------------------------------------------------------------ 配件 */

class AccPage extends StatefulWidget {
  const AccPage({super.key, required this.data, required this.actions});

  final AppData data;
  final List<Widget> actions;

  @override
  State<AccPage> createState() => _AccPageState();
}

class _AccPageState extends State<AccPage> {
  int _tab = 0;
  String _query = '';

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    final needle = _query.trim().toLowerCase();
    final bodies = widget.data.accBodies.where((body) {
      if (needle.isEmpty) return true;
      return '${body.model} ${body.series}'.toLowerCase().contains(needle);
    }).toList()
      ..sort((a, b) => (yearOf(a.start) ?? 9999).compareTo(yearOf(b.start) ?? 9999));
    final parts = widget.data.accParts.where((part) {
      if (needle.isEmpty) return true;
      return '${part.name} ${part.type} ${part.note}'.toLowerCase().contains(needle);
    }).toList();

    return PageFrame(
      title: '相机配件',
      actions: widget.actions,
      child: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 6),
            child: p.SearchField(
              hintText: '搜索配件 / 机身',
              onChanged: (value) => setState(() => _query = value),
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<int>(
              segments: const [(0, '按机身'), (1, '按配件')],
              value: _tab,
              onChanged: (value) => setState(() => _tab = value),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 8, 20, 4),
            child: Align(
              alignment: Alignment.centerLeft,
              child: Text(
                _tab == 0 ? '${bodies.length} 台机身' : '${parts.length} 种配件',
                style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
              ),
            ),
          ),
          Expanded(
            child: _tab == 0
                ? ListView.builder(
                    padding: EdgeInsets.only(bottom: dockInset(context)),
                    itemCount: bodies.length,
                    itemBuilder: (context, index) {
                      final body = bodies[index];
                      final count = widget.data.accMap[body.model]?.length ?? 0;
                      return ListRowCard(
                        onPressed: () => _openBody(body.model),
                        title: Text(body.model, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                        subtitle: Text(
                          '${body.series} · ${body.start}',
                          style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                        ),
                        trailing: Text('$count 件', style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant)),
                      );
                    },
                  )
                : ListView.builder(
                    padding: EdgeInsets.only(bottom: dockInset(context)),
                    itemCount: parts.length,
                    itemBuilder: (context, index) {
                      final part = parts[index];
                      return ListRowCard(
                        onPressed: () => _openPart(part),
                        title: Row(
                          children: [
                            Expanded(
                              child: Text(
                                part.name,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
                              ),
                            ),
                            DotTag(text: part.type),
                          ],
                        ),
                        subtitle: Text(
                          part.note.isEmpty ? '适用 ${part.models.length} 台机身' : part.note,
                          maxLines: 2,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                        ),
                      );
                    },
                  ),
          ),
        ],
      ),
    );
  }

  Future<void> _openBody(String model) async {
    final items = widget.data.accMap[model] ?? const [];
    final scheme = p.ColorScheme.of(context);
    final grouped = <String, List<Map<String, dynamic>>>{};
    for (final item in items) {
      grouped.putIfAbsent('${item['type']}', () => []).add(item);
    }
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SheetBody(
        title: model,
        subtitle: '${items.length} 件原厂配件',
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            for (final entry in grouped.entries) ...[
              SectionTitle(entry.key),
              for (final item in entry.value)
                Padding(
                  padding: const EdgeInsets.symmetric(vertical: 3),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('${item['name']}', style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
                      if ('${item['note'] ?? ''}'.isNotEmpty)
                        Text(
                          '${item['note']}',
                          style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                        ),
                    ],
                  ),
                ),
            ],
          ],
        ),
      ),
    );
  }

  Future<void> _openPart(AccPart part) async {
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SheetBody(
        title: part.name,
        subtitle: '${part.type} · 适用 ${part.models.length} 台机身',
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (part.note.isNotEmpty) Padding(padding: const EdgeInsets.only(bottom: 8), child: Text(part.note)),
            for (final model in part.models)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 3),
                child: GestureDetector(
                  onTap: () {
                    Navigator.of(sheetContext).maybePop();
                    AppNav.openCamera.value = model;
                  },
                  child: Row(
                    children: [
                      Expanded(child: Text(model, style: const TextStyle(fontSize: 12))),
                      Text('›', style: TextStyle(fontSize: 13, color: p.ColorScheme.of(sheetContext).onSurfaceVariant)),
                    ],
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }
}

/* ---------------------------------------------------------------- 说明书 */

class ManualPage extends StatefulWidget {
  const ManualPage({super.key, required this.data, required this.actions});

  final AppData data;
  final List<Widget> actions;

  @override
  State<ManualPage> createState() => _ManualPageState();
}

class _ManualPageState extends State<ManualPage> {
  int _tab = 0;
  String _query = '';

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    final needle = _query.trim().toLowerCase();
    final cams = widget.data.manualCams
        .where((m) => needle.isEmpty || '${m.model} ${m.series} ${m.src}'.toLowerCase().contains(needle))
        .toList();
    final accs = widget.data.manualAccs
        .where((m) => needle.isEmpty || '${m.code} ${m.type} ${m.src}'.toLowerCase().contains(needle))
        .toList();

    return PageFrame(
      title: '说明书下载',
      subtitle: '${cams.length} 份相机 · ${accs.length} 份配件',
      actions: widget.actions,
      child: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 6),
            child: p.SearchField(
              hintText: '搜索型号 / 配件编号',
              onChanged: (value) => setState(() => _query = value),
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<int>(
              segments: const [(0, '相机说明书'), (1, '配件说明书')],
              value: _tab,
              onChanged: (value) => setState(() => _tab = value),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 8, 20, 4),
            child: Align(
              alignment: Alignment.centerLeft,
              child: Text(
                _tab == 0 ? '${cams.length} 份' : '${accs.length} 份',
                style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
              ),
            ),
          ),
          Expanded(
            child: ListView(
              padding: EdgeInsets.only(bottom: dockInset(context)),
              children: _tab == 0
                  ? [
                      for (final manual in cams)
                        ListRowCard(
                          onPressed: () => openUrl(manual.url),
                          title: Text(manual.model, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                          subtitle: Text(
                            '${manual.series} · 来源 ${manual.src}',
                            style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                          ),
                          trailing: Text('说明书 →', style: TextStyle(fontSize: 11.5, color: scheme.primary)),
                        ),
                    ]
                  : [
                      for (final manual in accs)
                        ListRowCard(
                          onPressed: () => openUrl(manual.url),
                          title: Text(manual.code, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w600)),
                          subtitle: Text(
                            '${manual.type} · 来源 ${manual.src}',
                            style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                          ),
                          trailing: Text('说明书 →', style: TextStyle(fontSize: 11.5, color: scheme.primary)),
                        ),
                    ],
            ),
          ),
        ],
      ),
    );
  }
}

/* ------------------------------------------------------------------ 更多 */

class MorePage extends StatefulWidget {
  const MorePage({super.key, required this.data, required this.actions});

  final AppData data;
  final List<Widget> actions;

  @override
  State<MorePage> createState() => _MorePageState();
}

class _MorePageState extends State<MorePage> {
  int _tab = 0;
  String _query = '';
  bool _onlyLinked = false;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    final needle = _query.trim().toLowerCase();
    return PageFrame(
      title: '更多内容',
      subtitle: '评测 · 千夜一夜 ${widget.data.nights.length} 期 · 日志 ${widget.data.changelog.length} 版',
      actions: widget.actions,
      child: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 6),
            child: p.SearchField(
              hintText: '搜索评测 / 夜话 / 日志',
              onChanged: (value) => setState(() => _query = value),
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<int>(
              segments: const [(0, '评测链接'), (1, '一千零一夜'), (2, '更新日志'), (3, '设置')],
              value: _tab,
              onChanged: (value) => setState(() => _tab = value),
            ),
          ),
          if (_tab == 0)
            Padding(
              padding: const EdgeInsets.fromLTRB(20, 8, 20, 0),
              child: Row(
                children: [
                  p.Chip(
                    label: '只看有链接',
                    selected: _onlyLinked,
                    onPressed: () => setState(() => _onlyLinked = !_onlyLinked),
                  ),
                ],
              ),
            ),
          Expanded(
            child: switch (_tab) {
              0 => _reviews(needle, scheme),
              1 => _nights(needle, scheme),
              2 => _changelog(needle, scheme),
              _ => _settings(scheme),
            },
          ),
        ],
      ),
    );
  }

  Widget _reviews(String needle, p.ColorScheme scheme) {
    final cams = widget.data.reviewCams.where((item) {
      if (_onlyLinked && item.review.isEmpty) return false;
      return needle.isEmpty || '${item.model} ${item.series} ${item.nick}'.toLowerCase().contains(needle);
    }).toList()
      ..sort((a, b) => (yearOf(a.start) ?? 9999).compareTo(yearOf(b.start) ?? 9999));
    final lenses = widget.data.reviewLenses.where((item) {
      if (_onlyLinked && item.review.isEmpty) return false;
      return needle.isEmpty || '${item.name} ${item.gen} ${item.nick}'.toLowerCase().contains(needle);
    }).toList()
      ..sort((a, b) => (yearOf(a.year) ?? 9999).compareTo(yearOf(b.year) ?? 9999));
    return ListView(
      padding: EdgeInsets.only(bottom: dockInset(context)),
      children: [
        SectionTitle('机身评测 · ${cams.length} 台'),
        for (final item in cams)
          ListRowCard(
            onPressed: item.review.isEmpty ? null : () => openUrl(item.review),
            title: Text(item.model, style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
            subtitle: Text(
              '${item.series} · ${item.start}',
              style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
            ),
            trailing: Text(
              item.review.isEmpty ? '—' : '查看 →',
              style: TextStyle(fontSize: 11, color: item.review.isEmpty ? scheme.onSurfaceVariant : scheme.primary),
            ),
          ),
        SectionTitle('镜头评测 · ${lenses.length} 支'),
        for (final item in lenses)
          ListRowCard(
            onPressed: item.review.isEmpty ? null : () => openUrl(item.review),
            title: Text(item.name, style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
            subtitle: Text(
              '${item.gen} · ${item.year}',
              style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
            ),
            trailing: Text(
              item.review.isEmpty ? '—' : '查看 →',
              style: TextStyle(fontSize: 11, color: item.review.isEmpty ? scheme.onSurfaceVariant : scheme.primary),
            ),
          ),
      ],
    );
  }

  Widget _nights(String needle, p.ColorScheme scheme) {
    final nights = widget.data.nights.where((night) {
      return needle.isEmpty ||
          '${night.no} ${night.lens} ${night.zh} ${night.gd}'.toLowerCase().contains(needle);
    });
    return ListView(
      padding: EdgeInsets.only(bottom: dockInset(context)),
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 10, 20, 6),
          child: Text(
            '尼康官方栏目「NIKKOR 千夜一夜物語」全部 ${widget.data.nights.length} 期',
            style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
          ),
        ),
        for (final night in nights)
          ListRowCard(
            onPressed: night.url.isEmpty ? null : () => openUrl(night.url),
            title: Row(
              children: [
                SizedBox(
                  width: 52,
                  child: Text(
                    night.no,
                    style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: scheme.primary),
                  ),
                ),
                Expanded(
                  child: Text(
                    night.lens,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600),
                  ),
                ),
                if (night.url.isNotEmpty)
                  Text('原文 →', style: TextStyle(fontSize: 10.5, color: scheme.primary)),
              ],
            ),
            subtitle: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(night.zh, style: const TextStyle(fontSize: 11.5)),
                Text(
                  night.gd,
                  maxLines: 3,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
                ),
              ],
            ),
          ),
      ],
    );
  }

  Widget _settings(p.ColorScheme scheme) {
    return ValueListenableBuilder<AppSettings>(
      valueListenable: settingsNotifier,
      builder: (context, settings, _) => ListView(
        padding: EdgeInsets.only(bottom: dockInset(context)),
        children: [
          const SectionTitle('外观模式'),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<p.ThemeMode>(
              segments: const [
                (p.ThemeMode.system, '跟随系统'),
                (p.ThemeMode.light, '浅色'),
                (p.ThemeMode.dark, '深色'),
              ],
              value: settings.mode,
              onChanged: (value) =>
                  updateSettings(settings.copyWith(mode: value)),
            ),
          ),
          const SectionTitle('配色风格'),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<p.ColorStyle>(
              segments: [
                for (final style in p.ColorStyle.values)
                  (style, styleLabels[style]!),
              ],
              value: settings.style,
              onChanged: (value) =>
                  updateSettings(settings.copyWith(style: value)),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 6, 20, 0),
            child: Text(
              '全部颜色由单一色种（尼康黄）生成：鲜明强调、着色背景、柔和、单色。',
              style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
            ),
          ),
          const SectionTitle('液态玻璃'),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<p.LiquidGlassQuality?>(
              segments: glassOptions,
              value: settings.glass,
              onChanged: (value) => updateSettings(
                value == null
                    ? settings.copyWith(glassOff: true)
                    : settings.copyWith(glass: value),
              ),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 6, 20, 0),
            child: Text(
              '极致档使用更高分辨率背景采样，低端机建议标准或关闭。',
              style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
            ),
          ),
          const SectionTitle('数据'),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.Card(
              child: p.ListRow(
                title: const Text('数据版本'),
                subtitle: const Text('启动时自动检查线上更新，失败则使用本地缓存或内置数据'),
                trailing: ValueListenableBuilder<String>(
                  valueListenable: dataVersionNotifier,
                  builder: (context, version, _) => Text(
                    version,
                    style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                  ),
                ),
              ),
            ),
          ),
          const SectionTitle('关于'),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.Card(
              child: p.ListRow(
                title: const Text('应用版本'),
                subtitle: Text('App $appVersion（build $appBuild）· $appReleaseDate'),
                trailing: Text('GPL-3.0', style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant)),
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _changelog(String needle, p.ColorScheme scheme) {
    final logs = widget.data.changelog.where((log) {
      return needle.isEmpty ||
          '${log.version} ${log.title} ${log.items.join(' ')}'.toLowerCase().contains(needle);
    });
    return ListView(
      padding: EdgeInsets.only(bottom: dockInset(context)),
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 10, 20, 4),
          child: Text(
            '本次运行版本 App $appVersion（build $appBuild）· 发布于 $appReleaseDate',
            style: TextStyle(fontSize: 11.5, fontWeight: FontWeight.w600, color: scheme.primary),
          ),
        ),
        for (final change in appChangelog) ...[
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 10, 20, 4),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text('App ${change.version}', style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w700)),
                    if (change.current) ...[
                      const SizedBox(width: 6),
                      const DotTag(text: '当前', color: Color(0xFF8A6D00), background: Color(0xFFFFF6CC)),
                    ],
                    const Spacer(),
                    Text(change.date, style: TextStyle(fontSize: 10, color: scheme.onSurfaceVariant)),
                  ],
                ),
                Padding(
                  padding: const EdgeInsets.only(top: 3),
                  child: Text(change.title, style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
                ),
                for (final item in change.items)
                  Padding(
                    padding: const EdgeInsets.only(top: 2),
                    child: Text('· $item', style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant)),
                  ),
              ],
            ),
          ),
          const p.Divider(height: 1),
        ],
        const SizedBox(height: 6),

        Padding(
          padding: const EdgeInsets.fromLTRB(20, 10, 20, 4),
          child: Text(
            '首个版本记为 beta0.01，之后每次迭代 +0.01。',
            style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
          ),
        ),
        for (final log in logs)
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 10, 20, 4),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text(log.version, style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w700)),
                    if (log.current) ...[
                      const SizedBox(width: 6),
                      const DotTag(text: '当前', color: Color(0xFF8A6D00), background: Color(0xFFFFF6CC)),
                    ],
                    const Spacer(),
                    Text(log.date, style: TextStyle(fontSize: 10, color: scheme.onSurfaceVariant)),
                  ],
                ),
                Padding(
                  padding: const EdgeInsets.only(top: 3),
                  child: Text(log.title, style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600)),
                ),
                for (final item in log.items)
                  Padding(
                    padding: const EdgeInsets.only(top: 2),
                    child: Text('· $item', style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant)),
                  ),
              ],
            ),
          ),
      ],
    );
  }
}




