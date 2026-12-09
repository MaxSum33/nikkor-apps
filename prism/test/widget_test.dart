import 'package:flutter_test/flutter_test.dart';
import 'package:nikkor_prism/data.dart';

void main() {
  test('lens filter matches by generation', () {
    final lens = Lens({
      'id': 1,
      'name': 'NIKKOR 50mm f/1.8',
      'gen': 'AI-S',
      'cls': '手动定焦',
      'tier': '消费',
      'focal': '50',
      'ap': '1.8',
      'weight': '215',
      'af': '否',
      'vr': '否',
      'gold': '否',
      'start': '1981',
    });
    expect(const LensFilter().matches(lens), isTrue);
    expect(const LensFilter(gens: {'AF-S'}).matches(lens), isFalse);
    expect(const LensFilter(gens: {'AI-S'}).matches(lens), isTrue);
  });
}
