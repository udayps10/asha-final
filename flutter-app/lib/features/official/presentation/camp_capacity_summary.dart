import 'package:flutter/material.dart';
import '../../../data/models/camp.dart';

class CampCapacitySummary extends StatelessWidget {
  const CampCapacitySummary({super.key, required this.camp});
  final Camp camp;

  @override
  Widget build(BuildContext context) {
    final spaces = camp.availableSpaces;
    final color = spaces == null
        ? Colors.blueGrey
        : spaces <= 0
        ? Colors.deepOrange
        : camp.capacityStatus == 'Nearly full'
        ? Colors.amber.shade900
        : Colors.teal;
    final updated = camp.updatedAt?.toLocal();
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          camp.capacityStatus,
          style: TextStyle(color: color, fontWeight: FontWeight.bold),
        ),
        if (spaces != null) ...[
          const SizedBox(height: 4),
          Text(
            '${camp.currentOccupancy} / ${camp.maximumCapacity} occupied · $spaces spaces available',
          ),
        ],
        if (updated != null)
          Text(
            'Updated ${updated.day}/${updated.month}/${updated.year} ${updated.hour.toString().padLeft(2, '0')}:${updated.minute.toString().padLeft(2, '0')}',
            style: Theme.of(context).textTheme.bodySmall,
          ),
      ],
    );
  }
}
