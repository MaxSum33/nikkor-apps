import 'dart:convert';

import 'package:flutter/services.dart' show rootBundle;

import 'remote_data.dart';

String str(Map<String, dynamic> m, String key) {
  final v = m[key];
  return v == null ? '' : '$v';
}

int integer(Map<String, dynamic> m, String key, [int fallback = 0]) {
  final v = m[key];
  return v is num ? v.toInt() : int.tryParse('$v') ?? fallback;
}

bool truthy(Map<String, dynamic> m, String key) => m[key] == true;

num? numOrNull(String text) {
  final match = RegExp(r'\d+(?:\.\d+)?').firstMatch(text);
  return match == null ? null : num.parse(match.group(0)!);
}

int? yearOf(String text) {
  final match = RegExp(r'(?:19|20)\d{2}').firstMatch(text);
  return match == null ? null : int.parse(match.group(0)!);
}

String grouped(int value) {
  final digits = value.toString();
  final out = StringBuffer();
  for (var i = 0; i < digits.length; i++) {
    if (i > 0 && (digits.length - i) % 3 == 0) out.write(',');
    out.write(digits[i]);
  }
  return out.toString();
}

/* ------------------------------------------------------------------ 镜头 */

class Lens {
  Lens(this.m);

  final Map<String, dynamic> m;

  int get id => integer(m, 'id');
  String get name => str(m, 'name');
  String get brand => str(m, 'brand');
  String get gen => str(m, 'gen');
  String get cls => str(m, 'cls');
  String get tier => str(m, 'tier');
  String get focal => str(m, 'focal');
  String get ap => str(m, 'ap');
  String get optics => str(m, 'optics');
  String get filter => str(m, 'filter');
  String get weight => str(m, 'weight');
  String get af => str(m, 'af');
  String get vr => str(m, 'vr');
  String get gold => str(m, 'gold');
  String get motor => str(m, 'motor');
  String get aptype => str(m, 'aptype');
  String get frame => str(m, 'frame');
  String get feat => str(m, 'feat');
  String get naming => str(m, 'naming');
  String get nick => str(m, 'nick');
  String get start => str(m, 'start');
  String get end => str(m, 'end');
  String get note => str(m, 'note');
  String get review => str(m, 'review');
  String get serialQty => str(m, 'serial_qty');
  String get prodDates => str(m, 'prod_dates');
  String get hood => str(m, 'hood');
  String get caseName => str(m, 'case');
  String get designer => str(m, 'designer');
  String get designerSrc => str(m, 'designer_src');
  String get designerZh => str(m, 'designer_zh');

  int get lensRarity => integer(m, 'lens_rarity');
  num? get apNum => numOrNull(ap);
  num? get weightNum => numOrNull(weight);
  num? get filterNum =>
      filter.contains('后置') || filter.contains('内置') ? null : numOrNull(filter);
  int? get startYear => yearOf(start);

  List<num> get span {
    final numbers = RegExp(r'\d+(?:\.\d+)?')
        .allMatches(focal)
        .map((match) => num.parse(match.group(0)!))
        .toList();
    if (numbers.isEmpty) return [9999, 9999];
    if (numbers.length == 1) return [numbers.first, numbers.first];
    return [numbers.first, numbers.last];
  }

  bool get hasNick => nick.isNotEmpty && !['无', '—', '-', '–'].contains(nick);
  bool get isGold => gold == '是';
  bool get isAf => af == '是';
  bool get hasVr => vr == '是';
  String get weightText => weightNum == null ? '—' : grouped(weightNum!.toInt());

  List<Map<String, dynamic>> get serialRows =>
      (m['serial_rows'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>();
  List<Map<String, dynamic>> get accItems =>
      (m['acc_items'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>();
}

class Designer {
  Designer(this.m);

  final Map<String, dynamic> m;

  String get name => str(m, 'name');
  String get zh => str(m, 'zh');
  String get latin => str(m, 'latin');
  String get note => str(m, 'note');
  String get displayName => zh.isNotEmpty ? zh : name;
  List<Map<String, dynamic>> get lenses =>
      (m['lenses'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>();
}

/* ------------------------------------------------------------------ 相机 */

class Camera {
  Camera(this.m);

  final Map<String, dynamic> m;

  int get id => integer(m, 'id');
  String get model => str(m, 'model');
  String get series => str(m, 'series');
  String get start => str(m, 'start');
  String get end => str(m, 'end');
  String get type => str(m, 'type');
  String get coupling => str(m, 'coupling');
  String get shutter => str(m, 'shutter');
  String get shType => str(m, 'shType');
  String get modes => str(m, 'modes');
  String get iso => str(m, 'iso');
  String get meter => str(m, 'meter');
  String get comp => str(m, 'comp');
  String get disp => str(m, 'disp');
  String get ml => str(m, 'ml');
  String get ael => str(m, 'ael');
  String get st => str(m, 'st');
  String get me => str(m, 'me');
  String get sync => str(m, 'sync');
  String get power => str(m, 'power');
  String get battery => str(m, 'battery');
  String get mp => str(m, 'mp');
  String get sensor => str(m, 'sensor');
  String get processor => str(m, 'processor');
  String get processorNote => str(m, 'processor_note');
  String get compat => str(m, 'compat');
  String get nick => str(m, 'nick');
  String get note => str(m, 'note');
  String get production => str(m, 'production');
  String get manual => str(m, 'manual');
  String get review => str(m, 'review');
  int get rarity => integer(m, 'rarity');
  int get reliability => integer(m, 'reliability');
  int? get startYear => yearOf(start);

  String get years {
    if (start.isEmpty) return '—';
    if (end.isEmpty || ['不详', '—', '-', '不明'].contains(end)) return '$start–';
    return '$start–$end';
  }

  List<Map<String, dynamic>> get variants =>
      (m['variants'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>();
  List<Map<String, dynamic>> get mounts =>
      (m['mounts'] as List<dynamic>? ?? const []).cast<Map<String, dynamic>>();
  List<String> get issues =>
      (m['issues'] as List<dynamic>? ?? const []).map((e) => '$e').toList();
}

class ThirdCamera {
  ThirdCamera(this.m);

  final Map<String, dynamic> m;

  String get brand => str(m, 'brand');
  String get model => str(m, 'model');
  String get start => str(m, 'start');
  String get end => str(m, 'end');
  String get type => str(m, 'type');
  String get mp => str(m, 'mp');
}

class NikonosCamera {
  NikonosCamera(this.m);
  final Map<String, dynamic> m;
  String get model => str(m, 'model');
  String get start => str(m, 'start');
  String get end => str(m, 'end');
  String get depth => str(m, 'depth');
  String get lens => str(m, 'lens');
  String get mount => str(m, 'mount');
  String get shutter => str(m, 'shutter');
  String get iso => str(m, 'iso');
  String get meter => str(m, 'meter');
  String get note => str(m, 'note');
}

class IxCamera {
  IxCamera(this.m);
  final Map<String, dynamic> m;
  String get model => str(m, 'model');
  String get start => str(m, 'start');
  String get end => str(m, 'end');
  String get mount => str(m, 'mount');
  String get frame => str(m, 'frame');
  String get lens => str(m, 'lens');
  String get note => str(m, 'note');
}

/* -------------------------------------------------------------- 配件/说明 */

class AccBody {
  AccBody(this.m);
  final Map<String, dynamic> m;
  String get model => str(m, 'model');
  String get series => str(m, 'series');
  String get start => str(m, 'start');
}

class AccPart {
  AccPart(this.m);
  final Map<String, dynamic> m;
  String get name => str(m, 'name');
  String get type => str(m, 'type');
  String get note => str(m, 'note');
  List<String> get models =>
      (m['models'] as List<dynamic>? ?? const []).map((e) => '$e').toList();
}

class ManualCam {
  ManualCam(this.m);
  final Map<String, dynamic> m;
  String get model => str(m, 'model');
  String get series => str(m, 'series');
  String get url => str(m, 'url');
  String get src => str(m, 'src');
}

class ManualAcc {
  ManualAcc(this.m);
  final Map<String, dynamic> m;
  String get code => str(m, 'code');
  String get type => str(m, 'type');
  String get url => str(m, 'url');
  String get src => str(m, 'src');
}

/* ------------------------------------------------------------------ 更多 */

class Night {
  Night(this.m);
  final Map<String, dynamic> m;
  String get no => str(m, 'no');
  String get lens => str(m, 'lens');
  String get zh => str(m, 'zh');
  String get gd => str(m, 'gd');
  String get url => str(m, 'url');
}

class ChangeLog {
  ChangeLog(this.m);
  final Map<String, dynamic> m;
  String get version => str(m, 'version');
  String get date => str(m, 'date');
  bool get current => truthy(m, 'current');
  String get title => str(m, 'title');
  List<String> get items =>
      (m['items'] as List<dynamic>? ?? const []).map((e) => '$e').toList();
}

class ReviewLens {
  ReviewLens(this.m);
  final Map<String, dynamic> m;
  String get name => str(m, 'name');
  String get gen => str(m, 'gen');
  String get year => str(m, 'year');
  String get nick => str(m, 'nick');
  String get review => str(m, 'review');
}

class ReviewCam {
  ReviewCam(this.m);
  final Map<String, dynamic> m;
  String get model => str(m, 'model');
  String get series => str(m, 'series');
  String get start => str(m, 'start');
  String get nick => str(m, 'nick');
  String get review => str(m, 'review');
}

/* -------------------------------------------------------------- 数据集 */

class AppData {
  AppData({
    required this.lenses,
    required this.thirdLenses,
    required this.designers,
    required this.cameras,
    required this.thirdCameras,
    required this.nikonos,
    required this.ix,
    required this.bodyAccessories,
    required this.seriesOrder,
    required this.seriesColor,
    required this.couplings,
    required this.accBodies,
    required this.accMap,
    required this.accParts,
    required this.manualCams,
    required this.manualAccs,
    required this.reviewLenses,
    required this.reviewCams,
    required this.nights,
    required this.changelog,
  });

  final List<Lens> lenses;
  final List<Lens> thirdLenses;
  final List<Designer> designers;
  final List<Camera> cameras;
  final List<ThirdCamera> thirdCameras;
  final List<NikonosCamera> nikonos;
  final List<IxCamera> ix;
  final Map<String, List<Map<String, dynamic>>> bodyAccessories;
  final List<String> seriesOrder;
  final Map<String, String> seriesColor;
  final List<String> couplings;
  final List<AccBody> accBodies;
  final Map<String, List<Map<String, dynamic>>> accMap;
  final List<AccPart> accParts;
  final List<ManualCam> manualCams;
  final List<ManualAcc> manualAccs;
  final List<ReviewLens> reviewLenses;
  final List<ReviewCam> reviewCams;
  final List<Night> nights;
  final List<ChangeLog> changelog;

  bool get isEmpty => lenses.isEmpty;
}

Future<Map<String, dynamic>> _asset(String name) async {
  final cached = await RemoteData.cached(name);
  final text = cached ?? await rootBundle.loadString('assets/data/$name');
  return jsonDecode(text) as Map<String, dynamic>;
}

List<Map<String, dynamic>> maps(Object? value) =>
    (value as List<dynamic>? ?? const []).cast<Map<String, dynamic>>();

Future<AppData> loadAppData() async {
  final lensJson = await _asset('lenses.json');
  final cameraJson = await _asset('cameras.json');
  final accJson = await _asset('acc.json');
  final manualJson = await _asset('manuals.json');
  final moreJson = await _asset('more.json');

  final accRaw = (accJson['accs'] as Map<String, dynamic>? ?? const {});
  final bodyAccRaw =
      (cameraJson['accs'] as Map<String, dynamic>? ?? const {});
  final seriesColorRaw =
      (cameraJson['seriesColor'] as Map<String, dynamic>? ?? const {});
  final reviews = (moreJson['reviews'] as Map<String, dynamic>? ?? const {});

  return AppData(
    lenses: maps(lensJson['nk']).map(Lens.new).toList(),
    thirdLenses: maps(lensJson['tk']).map(Lens.new).toList(),
    designers: maps(lensJson['ds']).map(Designer.new).toList(),
    cameras: maps(cameraJson['cams']).map(Camera.new).toList(),
    thirdCameras: maps(cameraJson['third']).map(ThirdCamera.new).toList(),
    nikonos: maps(cameraJson['nikonos']).map(NikonosCamera.new).toList(),
    ix: maps(cameraJson['ix']).map(IxCamera.new).toList(),
    bodyAccessories: bodyAccRaw.map(
      (key, value) => MapEntry(key, maps(value)),
    ),
    seriesOrder:
        (cameraJson['seriesOrder'] as List<dynamic>? ?? const [])
            .map((e) => '$e')
            .toList(),
    seriesColor: seriesColorRaw.map((k, v) => MapEntry(k, '$v')),
    couplings: (cameraJson['couplings'] as List<dynamic>? ?? const [])
        .map((e) => '$e')
        .toList(),
    accBodies: maps(accJson['bodies']).map(AccBody.new).toList(),
    accMap: accRaw.map((key, value) => MapEntry(key, maps(value))),
    accParts: maps(accJson['parts']).map(AccPart.new).toList(),
    manualCams: maps(manualJson['cams']).map(ManualCam.new).toList(),
    manualAccs: maps(manualJson['accs']).map(ManualAcc.new).toList(),
    reviewLenses: maps(reviews['lenses']).map(ReviewLens.new).toList(),
    reviewCams: maps(reviews['cams']).map(ReviewCam.new).toList(),
    nights: maps(moreJson['nights']).map(Night.new).toList(),
    changelog: maps(moreJson['changelog']).map(ChangeLog.new).toList(),
  );
}

/* -------------------------------------------------------------- 镜头筛选 */

enum Tri { all, yes, no }

class LensFilter {
  const LensFilter({
    this.query = '',
    this.gens = const {},
    this.classes = const {},
    this.tiers = const {},
    this.brands = const {},
    this.af = Tri.all,
    this.vr = Tri.all,
    this.gold = Tri.all,
    this.ap,
    this.focalMin,
    this.focalMax,
    this.weightMin,
    this.weightMax,
    this.diameterMin,
    this.diameterMax,
    this.yearMin,
    this.yearMax,
  });

  final String query;
  final Set<String> gens;
  final Set<String> classes;
  final Set<String> tiers;
  final Set<String> brands;
  final Tri af;
  final Tri vr;
  final Tri gold;
  final String? ap;
  final String? focalMin;
  final String? focalMax;
  final String? weightMin;
  final String? weightMax;
  final String? diameterMin;
  final String? diameterMax;
  final String? yearMin;
  final String? yearMax;

  int get activeCount {
    var count = 0;
    if (gens.isNotEmpty) count++;
    if (classes.isNotEmpty) count++;
    if (tiers.isNotEmpty) count++;
    if (brands.isNotEmpty) count++;
    if (af != Tri.all) count++;
    if (vr != Tri.all) count++;
    if (gold != Tri.all) count++;
    if (ap != null) count++;
    if (focalMin != null || focalMax != null) count++;
    if (weightMin != null || weightMax != null) count++;
    if (diameterMin != null || diameterMax != null) count++;
    if (yearMin != null || yearMax != null) count++;
    return count;
  }

  bool matches(Lens lens) {
    if (gens.isNotEmpty && !gens.contains(lens.gen)) return false;
    if (classes.isNotEmpty && !classes.contains(lens.cls)) return false;
    if (tiers.isNotEmpty && !tiers.contains(lens.tier)) return false;
    if (brands.isNotEmpty && !brands.contains(lens.brand)) return false;
    if (!_tri(af, lens.isAf)) return false;
    if (!_tri(vr, lens.hasVr)) return false;
    if (!_tri(gold, lens.isGold)) return false;

    final aperture = num.tryParse(ap ?? '');
    if (aperture != null) {
      final value = lens.apNum;
      if (value == null || (value - aperture).abs() > 1e-6) return false;
    }

    final fMin = num.tryParse(focalMin ?? '');
    final fMax = num.tryParse(focalMax ?? '');
    if (fMin != null && lens.span[1] < fMin) return false;
    if (fMax != null && lens.span[0] > fMax) return false;

    final wMin = num.tryParse(weightMin ?? '');
    final wMax = num.tryParse(weightMax ?? '');
    if (wMin != null || wMax != null) {
      final weight = lens.weightNum;
      if (weight == null) return false;
      if (wMin != null && weight < wMin) return false;
      if (wMax != null && weight > wMax) return false;
    }

    final dMin = num.tryParse(diameterMin ?? '');
    final dMax = num.tryParse(diameterMax ?? '');
    if (dMin != null || dMax != null) {
      final diameter = lens.filterNum;
      if (diameter == null) return false;
      if (dMin != null && diameter < dMin) return false;
      if (dMax != null && diameter > dMax) return false;
    }

    final yMin = int.tryParse(yearMin ?? '');
    final yMax = int.tryParse(yearMax ?? '');
    if (yMin != null || yMax != null) {
      final year = lens.startYear;
      if (year == null) return false;
      if (yMin != null && year < yMin) return false;
      if (yMax != null && year > yMax) return false;
    }

    if (query.isNotEmpty) {
      final needle = query.toLowerCase();
      final hay = [
        lens.name,
        lens.nick,
        lens.feat,
        lens.naming,
        lens.note,
        lens.gen,
        lens.tier,
        lens.brand,
      ].join(' ').toLowerCase();
      if (!hay.contains(needle)) return false;
    }
    return true;
  }

  static bool _tri(Tri tri, bool value) => switch (tri) {
    Tri.all => true,
    Tri.yes => value,
    Tri.no => !value,
  };

  LensFilter copyWith({
    String? query,
    Set<String>? gens,
    Set<String>? classes,
    Set<String>? tiers,
    Set<String>? brands,
    Tri? af,
    Tri? vr,
    Tri? gold,
    String? ap,
    bool clearAp = false,
    String? focalMin,
    String? focalMax,
    String? weightMin,
    String? weightMax,
    String? diameterMin,
    String? diameterMax,
    String? yearMin,
    String? yearMax,
  }) => LensFilter(
    query: query ?? this.query,
    gens: gens ?? this.gens,
    classes: classes ?? this.classes,
    tiers: tiers ?? this.tiers,
    brands: brands ?? this.brands,
    af: af ?? this.af,
    vr: vr ?? this.vr,
    gold: gold ?? this.gold,
    ap: clearAp ? null : (ap ?? this.ap),
    focalMin: focalMin ?? this.focalMin,
    focalMax: focalMax ?? this.focalMax,
    weightMin: weightMin ?? this.weightMin,
    weightMax: weightMax ?? this.weightMax,
    diameterMin: diameterMin ?? this.diameterMin,
    diameterMax: diameterMax ?? this.diameterMax,
    yearMin: yearMin ?? this.yearMin,
    yearMax: yearMax ?? this.yearMax,
  );
}

const genOrder = [
  'Auto',
  'AI',
  'AI-S',
  'Series E',
  'PC',
  'PC-E',
  'AF',
  'AF-D',
  'AF-I',
  'AF-S',
  'AF-P',
];

const genColors = {
  'Auto': 0xFF9AA4B2,
  'AI': 0xFF7D8998,
  'AI-S': 0xFF617080,
  'Series E': 0xFFBCC3CB,
  'PC': 0xFFA8825A,
  'PC-E': 0xFFC19A6B,
  'AF': 0xFF4A86C5,
  'AF-D': 0xFF2F6BA8,
  'AF-I': 0xFF245788,
  'AF-S': 0xFF1F4A73,
  'AF-P': 0xFF17395A,
  '手动': 0xFF8E97A5,
};

const clsOrder = ['手动定焦', '手动变焦', '自动定焦', '自动变焦'];
const nikkorTiers = ['顶级专业', '专业', '高端', '消费', '入门', '特殊用途'];
const apPresets = [
  '1.2',
  '1.4',
  '1.8',
  '2',
  '2.5',
  '2.8',
  '3.3',
  '3.5',
  '4',
  '4.5',
  '5',
  '5.6',
  '8',
  '9.5',
  '11',
];

int colorOfGen(String gen) => genColors[gen] ?? 0xFF69707D;

int colorOfSeries(String? hex) {
  if (hex == null || hex.isEmpty) return 0xFF69707D;
  final value = int.tryParse(hex.replaceFirst('#', ''), radix: 16);
  return value == null ? 0xFF69707D : 0xFF000000 | value;
}


