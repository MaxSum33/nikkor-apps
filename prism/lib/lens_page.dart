import 'package:flutter/widgets.dart';
import 'package:prism_ui/prism_ui.dart' as p;

import 'data.dart';
import 'nav.dart';
import 'ui.dart';

class LensPage extends StatefulWidget {
  const LensPage({super.key, required this.data, required this.actions});

  final AppData data;
  final List<Widget> actions;

  @override
  State<LensPage> createState() => _LensPageState();
}

class _LensPageState extends State<LensPage> {
  int _tab = 0;

  @override
  void initState() {
    super.initState();
    AppNav.openDesigner.addListener(_onOpenDesigner);
  }

  void _onOpenDesigner() {
    final name = AppNav.openDesigner.value;
    if (name == null) return;
    AppNav.openDesigner.value = null;
    setState(() {
      _tab = 2;
      _query = name;
    });
  }

  @override
  void dispose() {
    AppNav.openDesigner.removeListener(_onOpenDesigner);
    super.dispose();
  }

  String _query = '';
  LensFilter _filter = const LensFilter();
  String _sortKey = '发布';
  bool _desc = false;

  static const _sortKeys = ['发布', '编号', '型号', '焦段', '光圈', '重量'];

  List<Lens> get _source => _tab == 1 ? widget.data.thirdLenses : widget.data.lenses;

  List<Lens> get _visible {
    final filter = _filter.copyWith(query: _query);
    final list = _source.where(filter.matches).toList();
    num sortValue(Lens lens) => switch (_sortKey) {
      '型号' => 0,
      '焦段' => lens.span[0] * 10000 + lens.span[1],
      '光圈' => lens.apNum ?? 9999,
      '重量' => lens.weightNum ?? 9999,
      '发布' => lens.startYear ?? 9999,
      _ => lens.id,
    };
    if (_sortKey == '型号') {
      list.sort((a, b) => a.name.toLowerCase().compareTo(b.name.toLowerCase()));
    } else {
      list.sort((a, b) => sortValue(a).compareTo(sortValue(b)));
    }
    if (_desc) {
      final reversed = list.reversed.toList();
      list
        ..clear()
        ..addAll(reversed);
    }
    return list;
  }

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    final visible = _tab < 2 ? _visible : const <Lens>[];
    final total = _tab == 1 ? widget.data.thirdLenses.length : widget.data.lenses.length;

    final activeFilters = _filter.activeCount;
    return PageFrame(
      title: _tab == 2 ? '尼康 F 卡口镜头设计师' : '尼康 F 卡口镜头全表',
      subtitle: _tab == 2
          ? '${widget.data.designers.length} 位设计师 · 千夜一夜'
          : '${visible.length} / $total 支 · ${_tab == 0 ? '原厂' : '副厂'} · ${_sortKey}${_desc ? ' ↓' : ' ↑'}${activeFilters == 0 ? '' : ' · 已筛选 $activeFilters 项'}',
      actions: widget.actions,
      extra: _tab == 2 ? null : _filterSummary(),
      child: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 6),
            child: p.SearchField(
              hintText: '搜索型号 / 外号 / 特性',
              onChanged: (value) => setState(() => _query = value),
            ),
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: p.SegmentedControl<int>(
              segments: const [(0, '原厂'), (1, '副厂'), (2, '设计师')],
              value: _tab,
              onChanged: (value) => setState(() => _tab = value),
            ),
          ),
          if (_tab < 2)
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 4),
              child: Row(
                children: [
                  _SmallButton(
                    label: _filter.activeCount == 0 ? '筛选' : '筛选 · ${_filter.activeCount}',
                    onPressed: _openFilter,
                  ),
                  const SizedBox(width: 8),
                  _SmallButton(
                    label: '$_sortKey ${_desc ? '↓' : '↑'}',
                    onPressed: _openSort,
                  ),
                  const Spacer(),
                  Text(
                    '${visible.length} / $total 支',
                    style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
                  ),
                ],
              ),
            ),
          Expanded(
            child: switch (_tab) {
              2 => _DesignerList(designers: widget.data.designers, query: _query, onOpenLens: _openLensByName),
              _ => _LensList(
                  lenses: visible,
                  onTap: (lens) => _openDetail(lens),
                  emptyText: '没有符合条件的镜头，试试放宽筛选。',
                  onReset: () {
                    setState(() {
                      _query = '';
                      _filter = const LensFilter();
                    });
                  },
                ),
            },
          ),
        ],
      ),
    );
  }

  Widget _filterSummary() {
    final chips = <Widget>[];
    for (final gen in _filter.gens) {
      chips.add(p.Chip(
        label: gen,
        selected: true,
        onDeleted: () => setState(() => _filter = _filter.copyWith(gens: {..._filter.gens}..remove(gen))),
      ));
    }
    for (final cls in _filter.classes) {
      chips.add(p.Chip(
        label: cls,
        selected: true,
        onDeleted: () => setState(() => _filter = _filter.copyWith(classes: {..._filter.classes}..remove(cls))),
      ));
    }
    for (final tier in _filter.tiers) {
      chips.add(p.Chip(
        label: tier,
        selected: true,
        onDeleted: () => setState(() => _filter = _filter.copyWith(tiers: {..._filter.tiers}..remove(tier))),
      ));
    }
    final numeric = _filter.ap != null ||
        _filter.focalMin != null || _filter.focalMax != null ||
        _filter.weightMin != null || _filter.weightMax != null ||
        _filter.diameterMin != null || _filter.diameterMax != null ||
        _filter.yearMin != null || _filter.yearMax != null;
    if (numeric) {
      chips.add(p.Chip(
        label: '数值条件',
        selected: true,
        onDeleted: () => setState(() => _filter = _filter.copyWith(
          clearAp: true, focalMin: '', focalMax: '', weightMin: '', weightMax: '',
          diameterMin: '', diameterMax: '', yearMin: '', yearMax: '',
        )),
      ));
    }
    if (chips.isEmpty) return const SizedBox.shrink();
    return Wrap(spacing: 6, runSpacing: 4, children: chips);
  }

  Future<void> _openFilter() async {
    final result = await p.showSheet<LensFilter>(
      context: context,
      builder: (sheetContext) => _LensFilterSheet(
        initial: _filter,
        isThirdParty: _tab == 1,
        brands: widget.data.thirdLenses
            .map((lens) => lens.brand)
            .where((brand) => brand.isNotEmpty)
            .toSet()
            .toList()
          ..sort(),
        source: _source,
      ),
    );
    if (result != null) setState(() => _filter = result);
  }

  Future<void> _openSort() async {
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SheetBody(
        title: '排序',
        child: Column(
          children: [
            for (final key in _sortKeys)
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
                    trailing: _sortKey == key
                        ? Text(_desc ? '↓' : '↑')
                        : null,
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }

  void _openLensByName(String name) {
    final all = [...widget.data.lenses, ...widget.data.thirdLenses];
    final match = all.where((lens) => lens.name == name).toList();
    if (match.isEmpty) return;
    _openDetail(match.first);
  }

  Future<void> _openDetail(Lens lens) async {
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => _LensSheet(lens: lens),
    );
  }
}

class _SmallButton extends StatelessWidget {
  const _SmallButton({required this.label, required this.onPressed});

  final String label;
  final VoidCallback onPressed;

  @override
  Widget build(BuildContext context) {
    return p.Card(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
      onPressed: onPressed,
      child: Text(label, style: const TextStyle(fontSize: 12.5)),
    );
  }
}

class _LensList extends StatelessWidget {
  const _LensList({
    required this.lenses,
    required this.onTap,
    required this.emptyText,
    this.onReset,
  });

  final List<Lens> lenses;
  final ValueChanged<Lens> onTap;
  final String emptyText;
  final VoidCallback? onReset;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    if (lenses.isEmpty) {
      return EmptyState(
        message: emptyText,
        actions: [
          if (onReset != null)
            p.FilledButton(
              onPressed: onReset,
              child: const Text('清空搜索与筛选'),
            ),
        ],
      );
    }
    final entries = <Object>[];
    String? currentGen;
    for (final lens in lenses) {
      if (lens.gen != currentGen) {
        currentGen = lens.gen;
        entries.add(currentGen);
      }
      entries.add(lens);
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
                  width: 8, height: 8,
                  decoration: BoxDecoration(shape: BoxShape.circle, color: Color(colorOfGen(entry))),
                ),
                const SizedBox(width: 6),
                Text('$entry · ${lenses.where((l) => l.gen == entry).length} 支',
                    style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, letterSpacing: 0.4, color: scheme.onSurfaceVariant)),
              ],
            ),
          );
        }
        final lens = entry as Lens;
        return FadeInRow(
          index: index,
          child: ListRowCard(
          onPressed: () => onTap(lens),
          title: Row(
            children: [
              Expanded(
                child: Text(
                  lens.name,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: const TextStyle(fontSize: 13.5, fontWeight: FontWeight.w600),
                ),
              ),
              if (lens.hasNick)
                Padding(
                  padding: const EdgeInsets.only(left: 6),
                  child: Text(
                    lens.nick,
                    maxLines: 1,
                    style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                  ),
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
                DotTag(text: lens.gen, color: Color(colorOfGen(lens.gen))),
                if (lens.frame == 'DX') const DotTag(text: 'DX', color: Color(0xFFD14343)),
                Text('${lens.focal}mm', style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant)),
                if (lens.weightNum != null)
                  Text('${lens.weightText}g', style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant)),
                if (lens.filterNum != null)
                  Text('⌀${lens.filter}', style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant)),
                if (lens.isGold) const DotTag(text: '金圈', color: Color(0xFF8A6D00), background: Color(0xFFFFF6CC)),
                if (lens.hasVr) const DotTag(text: 'VR', color: Color(0xFF1F7A42)),
                if (!lens.isAf) const DotTag(text: 'MF'),
              ],
            ),
          ),
          trailing: Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              Text(
                'f/${lens.ap}',
                style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600),
              ),
              Text(
                lens.start,
                style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
              ),
            ],
          ),
          ),
        );
      },
    );
  }
}

class _DesignerList extends StatelessWidget {
  const _DesignerList({
    required this.designers,
    required this.query,
    required this.onOpenLens,
  });

  final List<Designer> designers;
  final String query;
  final ValueChanged<String> onOpenLens;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    final needle = query.trim().toLowerCase();
    final visible = designers.where((designer) {
      if (needle.isEmpty) return true;
      return designer.displayName.toLowerCase().contains(needle) ||
          designer.latin.toLowerCase().contains(needle) ||
          designer.lenses.any((lens) => '${lens['model']}'.toLowerCase().contains(needle));
    }).toList();

    return ListView(
      padding: EdgeInsets.only(top: 4, bottom: dockInset(context)),
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 2, 20, 8),
          child: Text(
            '${designers.length} 位设计师 · 千夜一夜',
            style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
          ),
        ),
        for (final designer in visible)
          ListRowCard(
            onPressed: () => _openDesigner(context, designer),
            title: Row(
              children: [
                Text(
                  designer.displayName,
                  style: const TextStyle(fontSize: 13.5, fontWeight: FontWeight.w600),
                ),
                const SizedBox(width: 6),
                Expanded(
                  child: Text(
                    designer.latin,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                  ),
                ),
                Text(
                  '${designer.lenses.length} 支',
                  style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                ),
              ],
            ),
            subtitle: Text(
              designer.lenses
                  .take(3)
                  .map((lens) => '${lens['model']}')
                  .join(' · '),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
            ),
          ),
      ],
    );
  }

  Future<void> _openDesigner(BuildContext context, Designer designer) async {
    final scheme = p.ColorScheme.of(context);
    await p.showSheet<void>(
      context: context,
      builder: (sheetContext) => SheetBody(
        title: designer.displayName,
        subtitle: [designer.name, designer.latin, '${designer.lenses.length} 支']
            .where((value) => value.isNotEmpty)
            .join(' · '),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (designer.note.isNotEmpty)
              Padding(
                padding: const EdgeInsets.only(bottom: 8),
                child: Text(designer.note),
              ),
            for (final lens in designer.lenses)
              GestureDetector(
                onTap: () => onOpenLens('${lens['model']}'),
                child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 4),
                child: Row(
                  children: [
                    DotTag(text: '${lens['gen']}', color: Color(colorOfGen('${lens['gen']}'))),
                    const SizedBox(width: 8),
                    Expanded(child: Text('${lens['model']}', style: const TextStyle(fontSize: 12.5))),
                    Text(
                      '${lens['src']}',
                      style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
                    ),
                    Text('›', style: TextStyle(fontSize: 13, color: scheme.onSurfaceVariant)),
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

class _LensSheet extends StatelessWidget {
  const _LensSheet({required this.lens});

  final Lens lens;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    final rows = <Widget>[
      KvRow(label: '卡口世代', value: lens.gen),
      KvRow(label: '光圈/信息', value: lens.aptype),
      KvRow(label: '焦距', value: '${lens.focal} mm'),
      KvRow(label: '画幅', value: lens.frame),
      KvRow(label: '最大光圈', value: 'f/${lens.ap}'),
      if (lens.hood.isNotEmpty) KvRow(label: '遮光罩', value: lens.hood),
      if (lens.caseName.isNotEmpty) KvRow(label: '皮套', value: lens.caseName),
      if (lens.serialQty.isNotEmpty)
        KvRow(
          label: '产量（序列号统计）',
          value: '${grouped(int.tryParse(lens.serialQty) ?? 0)} 支',
        ),
      if (lens.prodDates.isNotEmpty) KvRow(label: '生产年代', value: lens.prodDates),
      if (lens.lensRarity > 0)
        KvRow(
          label: '稀有度',
          value: '${stars(lens.lensRarity)}  ${lens.lensRarity}/5',
        ),
      KvRow(label: '光学结构', value: lens.optics),
      KvRow(label: '滤镜口径', value: lens.filter),
      KvRow(label: '重量', value: lens.weightNum == null ? '—' : '${lens.weightText} g'),
      KvRow(label: '自动对焦', value: lens.af),
      KvRow(label: '对焦马达', value: lens.motor),
      KvRow(label: '防抖', value: lens.vr),
      KvRow(label: '金圈', value: lens.gold),
      KvRow(label: '定位', value: lens.tier),
      KvRow(label: '特殊功能', value: lens.feat),
      KvRow(label: '官方命名', value: lens.naming),
      if (lens.designer.isNotEmpty)
        KvRow(
          label: '设计者',
          value: [
            if (lens.designerZh.isNotEmpty && lens.designerZh != lens.designer)
              '${lens.designerZh}（${lens.designer}）'
            else
              lens.designer,
            if (lens.designerSrc.isNotEmpty) '（${lens.designerSrc}）',
          ].join(),
        ),
      KvRow(label: '外号', value: lens.nick),
      KvRow(label: '发布', value: lens.start),
      KvRow(label: '停产', value: lens.end),
      KvRow(label: '备注', value: lens.note),
      KvRow(label: '分类', value: lens.cls),
    ];

    return SheetBody(
      title: lens.name,
      subtitle: '${lens.gen} · ${lens.focal}mm · f/${lens.ap} · ${lens.tier}',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              _Stat(label: '焦段', value: '${lens.focal}mm'),
              _Stat(label: '最大光圈', value: 'f/${lens.ap}'),
              _Stat(label: '重量', value: lens.weightNum == null ? '—' : '${lens.weightText}g'),
            ],
          ),
          const SizedBox(height: 6),
          ...rows,
          if (lens.serialRows.isNotEmpty) ...[
            const SectionTitle('序列号区间'),
            _SerialTable(rows: lens.serialRows),
            Text(
              '序列号数据来自 photosynthesis.co.nz（非官方）。',
              style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
            ),
          ],
          if (lens.accItems.isNotEmpty) ...[
            const SectionTitle('配件清单'),
            for (final item in lens.accItems)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 3),
                child: Row(
                  children: [
                    DotTag(text: '${item['type']}'),
                    const SizedBox(width: 6),
                    Expanded(child: Text('${item['name']}', style: const TextStyle(fontSize: 12))),
                    Text(
                      '${item['note'] ?? ''}',
                      style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant),
                    ),
                  ],
                ),
              ),
          ],
          if (lens.designer.isNotEmpty || lens.designerZh.isNotEmpty)
            GestureDetector(
              onTap: () {
                AppNav.openDesigner.value =
                    lens.designerZh.isNotEmpty ? lens.designerZh : lens.designer;
                Navigator.of(context).maybePop();
              },
              child: Padding(
                padding: const EdgeInsets.only(top: 10),
                child: Text(
                  '查看设计师 →',
                  style: TextStyle(fontSize: 12.5, color: scheme.primary),
                ),
              ),
            ),
          if (lens.review.isNotEmpty)
            Padding(
              padding: const EdgeInsets.only(top: 10),
              child: GestureDetector(
                onTap: () => openUrl(lens.review),
                child: Text(
                  '查看独立评测页 →',
                  style: TextStyle(fontSize: 12.5, color: scheme.primary),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _Stat extends StatelessWidget {
  const _Stat({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    return Expanded(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(value, style: TextStyle(fontSize: 17, fontWeight: FontWeight.w700, color: scheme.primary)),
          Text(label, style: TextStyle(fontSize: 10.5, color: scheme.onSurfaceVariant)),
        ],
      ),
    );
  }
}

class _SerialTable extends StatelessWidget {
  const _SerialTable({required this.rows});

  final List<Map<String, dynamic>> rows;

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    Widget cell(String text, int flex, {bool muted = false, bool bold = false}) => Expanded(
      flex: flex,
      child: Text(
        text,
        style: TextStyle(
          fontSize: 10.5,
          fontWeight: bold ? FontWeight.w700 : FontWeight.w400,
          color: muted ? scheme.onSurfaceVariant : scheme.onSurface,
        ),
      ),
    );
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.symmetric(vertical: 4),
          child: Row(
            children: [
              cell('工厂/产地', 11, bold: true),
              cell('起始', 10, bold: true),
              cell('已见区间', 16, bold: true),
              cell('数量', 7, bold: true),
              cell('年代', 14, bold: true),
            ],
          ),
        ),
        for (final row in rows)
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 3),
            child: Row(
              children: [
                cell('${row['factory'] ?? '—'}', 11),
                cell('${row['start'] ?? '—'}', 10),
                cell('${row['seen'] ?? '—'}', 16),
                cell('${row['qty'] ?? '—'}', 7),
                cell('${row['date'] ?? '—'}', 14),
              ],
            ),
          ),
      ],
    );
  }
}


class _LensFilterSheet extends StatefulWidget {
  const _LensFilterSheet({
    required this.initial,
    required this.isThirdParty,
    required this.brands,
    required this.source,
  });

  final LensFilter initial;
  final bool isThirdParty;
  final List<String> brands;
  final List<Lens> source;

  @override
  State<_LensFilterSheet> createState() => _LensFilterSheetState();
}

class _LensFilterSheetState extends State<_LensFilterSheet> {
  late final TextEditingController _ap =
      TextEditingController(text: widget.initial.ap ?? '');
  late final TextEditingController _focalMin =
      TextEditingController(text: widget.initial.focalMin ?? '');
  late final TextEditingController _focalMax =
      TextEditingController(text: widget.initial.focalMax ?? '');
  late final TextEditingController _weightMin =
      TextEditingController(text: widget.initial.weightMin ?? '');
  late final TextEditingController _weightMax =
      TextEditingController(text: widget.initial.weightMax ?? '');
  late final TextEditingController _diaMin =
      TextEditingController(text: widget.initial.diameterMin ?? '');
  late final TextEditingController _diaMax =
      TextEditingController(text: widget.initial.diameterMax ?? '');
  late final TextEditingController _yearMin =
      TextEditingController(text: widget.initial.yearMin ?? '');
  late final TextEditingController _yearMax =
      TextEditingController(text: widget.initial.yearMax ?? '');

  late Set<String> _gens = {...widget.initial.gens};
  late Set<String> _classes = {...widget.initial.classes};
  late Set<String> _tiers = {...widget.initial.tiers};
  late Set<String> _brands = {...widget.initial.brands};
  late Tri _af = widget.initial.af;
  late Tri _vr = widget.initial.vr;
  late Tri _gold = widget.initial.gold;

  static String? _valueOf(TextEditingController controller) {
    final text = controller.text.trim();
    return text.isEmpty ? null : text;
  }

  LensFilter get _draft {
    final ap = _valueOf(_ap);
    return LensFilter(
      gens: _gens,
      classes: _classes,
      tiers: _tiers,
      brands: _brands,
      af: _af,
      vr: _vr,
      gold: _gold,
      ap: ap == null ? null : _normalizeAperture(ap),
      focalMin: _valueOf(_focalMin),
      focalMax: _valueOf(_focalMax),
      weightMin: _valueOf(_weightMin),
      weightMax: _valueOf(_weightMax),
      diameterMin: _valueOf(_diaMin),
      diameterMax: _valueOf(_diaMax),
      yearMin: _valueOf(_yearMin),
      yearMax: _valueOf(_yearMax),
    );
  }

  static String _normalizeAperture(String text) {
    final value = num.tryParse(text);
    return value == null ? text : '$value';
  }

  int get _count => widget.source.where(_draft.matches).length;

  @override
  void dispose() {
    for (final controller in [
      _ap,
      _focalMin,
      _focalMax,
      _weightMin,
      _weightMax,
      _diaMin,
      _diaMax,
      _yearMin,
      _yearMax,
    ]) {
      controller.dispose();
    }
    super.dispose();
  }

  void _setRange(TextEditingController min, TextEditingController max, String? lo, String? hi) {
    min.text = lo ?? '';
    max.text = hi ?? '';
    setState(() {});
  }

  @override
  Widget build(BuildContext context) {
    final scheme = p.ColorScheme.of(context);
    return SheetBody(
      title: '筛选',
      subtitle: '当前条件匹配 $_count 支',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const SectionTitle('卡口世代'),
          _chipRow(genOrder, _gens, (value) => setState(() {
            if (!_gens.remove(value)) _gens.add(value);
          })),
          const SectionTitle('类型'),
          _chipRow(clsOrder, _classes, (value) => setState(() {
            if (!_classes.remove(value)) _classes.add(value);
          })),
          if (!widget.isThirdParty) ...[
            const SectionTitle('定位'),
            _chipRow(nikkorTiers, _tiers, (value) => setState(() {
              if (!_tiers.remove(value)) _tiers.add(value);
            })),
          ],
          if (widget.isThirdParty && widget.brands.isNotEmpty) ...[
            const SectionTitle('品牌'),
            _chipRow(widget.brands, _brands, (value) => setState(() {
              if (!_brands.remove(value)) _brands.add(value);
            })),
          ],
          const SectionTitle('自动对焦'),
          p.SegmentedControl<Tri>(
            segments: const [(Tri.all, '全部'), (Tri.yes, '是'), (Tri.no, '否')],
            value: _af,
            onChanged: (value) => setState(() => _af = value),
          ),
          const SectionTitle('防抖 VR'),
          p.SegmentedControl<Tri>(
            segments: const [(Tri.all, '全部'), (Tri.yes, '是'), (Tri.no, '否')],
            value: _vr,
            onChanged: (value) => setState(() => _vr = value),
          ),
          const SectionTitle('金圈'),
          p.SegmentedControl<Tri>(
            segments: const [(Tri.all, '全部'), (Tri.yes, '是'), (Tri.no, '否')],
            value: _gold,
            onChanged: (value) => setState(() => _gold = value),
          ),
          const SectionTitle('最大光圈（精确匹配）'),
          SizedBox(width: 150, child: _field(_ap, '输入如 2.8')),
          const SizedBox(height: 6),
          _apChips(),
          const SizedBox(height: 4),
          Text(
            '选 2.8 只显示 f/2.8 的镜头，不会带出 f/1.8、f/1.4；变焦按广角端计。',
            style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
          ),
          const SectionTitle('发布时间'),
          Row(
            children: [
              Expanded(child: _field(_yearMin, '起始年')),
              const Padding(padding: EdgeInsets.symmetric(horizontal: 6), child: Text('—')),
              Expanded(child: _field(_yearMax, '结束年')),
            ],
          ),
          const SizedBox(height: 6),
          _rangeChips(
            const [
              ('全部', null, null),
              ('1959–1979', '1959', '1979'),
              ('1980–1999', '1980', '1999'),
              ('2000–2009', '2000', '2009'),
              ('2010 以后', '2010', '2030'),
            ],
            _yearMin,
            _yearMax,
          ),
          const SectionTitle('焦距（mm）'),
          Row(
            children: [
              Expanded(child: _field(_focalMin, '最小')),
              const Padding(padding: EdgeInsets.symmetric(horizontal: 6), child: Text('—')),
              Expanded(child: _field(_focalMax, '最大')),
            ],
          ),
          const SizedBox(height: 6),
          _rangeChips(
            const [
              ('全部', null, null),
              ('广角 ≤35', '0', '35'),
              ('标准 35–85', '35', '85'),
              ('中长焦 85–200', '85', '200'),
              ('长焦 >200', '200', '9999'),
            ],
            _focalMin,
            _focalMax,
          ),
          const SectionTitle('重量（g）'),
          Row(
            children: [
              Expanded(child: _field(_weightMin, '最小')),
              const Padding(padding: EdgeInsets.symmetric(horizontal: 6), child: Text('—')),
              Expanded(child: _field(_weightMax, '最大')),
            ],
          ),
          const SizedBox(height: 6),
          _rangeChips(
            const [
              ('全部', null, null),
              ('≤500', '0', '500'),
              ('500–1000', '500', '1000'),
              ('1000–2000', '1000', '2000'),
              ('>2000', '2000', '99999'),
            ],
            _weightMin,
            _weightMax,
          ),
          const SectionTitle('滤镜口径（mm）'),
          Row(
            children: [
              Expanded(child: _field(_diaMin, '最小')),
              const Padding(padding: EdgeInsets.symmetric(horizontal: 6), child: Text('—')),
              Expanded(child: _field(_diaMax, '最大')),
            ],
          ),
          const SizedBox(height: 6),
          Wrap(
            spacing: 6,
            runSpacing: 6,
            children: [
              for (final diameter in const ['52', '62', '67', '72', '77', '82', '95'])
                p.Chip(
                  label: diameter,
                  selected: _diaMin.text == diameter && _diaMax.text == diameter,
                  onPressed: () => _setRange(_diaMin, _diaMax, diameter, diameter),
                ),
            ],
          ),
          Padding(
            padding: const EdgeInsets.only(top: 4),
            child: Text(
              '后置滤镜与内置转塔不计入口径区间。',
              style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
            ),
          ),
          const SizedBox(height: 16),
          Row(
            children: [
              Expanded(
                child: p.OutlinedButton(
                  onPressed: () => setState(() {
                    _gens = {};
                    _classes = {};
                    _tiers = {};
                    _brands = {};
                    _af = Tri.all;
                    _vr = Tri.all;
                    _gold = Tri.all;
                    for (final controller in [
                      _ap,
                      _focalMin,
                      _focalMax,
                      _weightMin,
                      _weightMax,
                      _diaMin,
                      _diaMax,
                      _yearMin,
                      _yearMax,
                    ]) {
                      controller.clear();
                    }
                  }),
                  child: const Text('重置'),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: p.FilledButton(
                  onPressed: () => Navigator.of(context).pop(_draft),
                  child: Text('显示 $_count 支结果'),
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
        ],
      ),
    );
  }

  Widget _field(TextEditingController controller, String hint) => p.TextField(
    controller: controller,
    keyboardType: const TextInputType.numberWithOptions(decimal: true),
    style: const TextStyle(fontSize: 13),
    decoration: p.InputDecoration(hintText: hint),
    onChanged: (_) => setState(() {}),
  );

  Widget _chipRow(List<String> values, Set<String> selection, ValueChanged<String> onTap) {
    return Wrap(
      spacing: 6,
      runSpacing: 6,
      children: [
        for (final value in values)
          p.Chip(
            label: value,
            selected: selection.contains(value),
            onPressed: () => onTap(value),
          ),
      ],
    );
  }

  Widget _apChips() {
    return Wrap(
      spacing: 6,
      runSpacing: 6,
      children: [
        p.Chip(
          label: '全部',
          selected: _ap.text.trim().isEmpty,
          onPressed: () => setState(() => _ap.clear()),
        ),
        for (final value in apPresets)
          p.Chip(
            label: value,
            selected: _ap.text.trim() == value,
            onPressed: () => setState(() => _ap.text = value),
          ),
      ],
    );
  }

  Widget _rangeChips(
    List<(String, String?, String?)> presets,
    TextEditingController min,
    TextEditingController max,
  ) {
    return Wrap(
      spacing: 6,
      runSpacing: 6,
      children: [
        for (final preset in presets)
          p.Chip(
            label: preset.$1,
            selected: min.text == (preset.$2 ?? '') && max.text == (preset.$3 ?? ''),
            onPressed: () => _setRange(min, max, preset.$2, preset.$3),
          ),
      ],
    );
  }
}


