import 'package:flutter/material.dart';
import 'package:flutter_map/flutter_map.dart';
import 'package:latlong2/latlong.dart';
import '../../../data/models/camp.dart';

class OfficialCampMap extends StatelessWidget {
  const OfficialCampMap({
    super.key,
    required this.camps,
    required this.onSelected,
  });
  final List<Camp> camps;
  final ValueChanged<Camp> onSelected;

  @override
  Widget build(BuildContext context) {
    final mapped = camps.where((camp) => camp.hasMapLocation).toList();
    if (mapped.isEmpty) {
      return const Center(
        child: Padding(
          padding: EdgeInsets.all(24),
          child: Text(
            'No camps with map coordinates in this view. Use the list to add or edit a camp location.',
          ),
        ),
      );
    }
    final points = mapped
        .map((camp) => LatLng(camp.latitude!, camp.longitude!))
        .toList();
    return Column(
      children: [
        if (mapped.length != camps.length)
          Padding(
            padding: const EdgeInsets.all(8),
            child: Text(
              '${camps.length - mapped.length} camps have no coordinates. They are available in the list.',
            ),
          ),
        const Padding(
          padding: EdgeInsets.all(8),
          child: Text(
            'Tap a camp to view or update it. Grey markers are inactive.',
          ),
        ),
        Expanded(
          child: FlutterMap(
            key: ValueKey(
              mapped
                  .map((c) => '${c.id}:${c.latitude}:${c.longitude}')
                  .join(','),
            ),
            options: MapOptions(
              initialCenter: points.first,
              initialZoom: 12,
              initialCameraFit: points.length > 1
                  ? CameraFit.bounds(
                      bounds: LatLngBounds.fromPoints(points),
                      padding: const EdgeInsets.all(65),
                      maxZoom: 15,
                    )
                  : null,
            ),
            children: [
              TileLayer(
                urlTemplate: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                userAgentPackageName: 'com.example.aasha',
              ),
              MarkerLayer(
                markers: mapped
                    .map(
                      (camp) => Marker(
                        point: LatLng(camp.latitude!, camp.longitude!),
                        width: 76,
                        height: 64,
                        child: Tooltip(
                          message: '${camp.name}: ${camp.capacityStatus}',
                          child: InkWell(
                            onTap: () => onSelected(camp),
                            child: Container(
                              padding: const EdgeInsets.all(4),
                              decoration: BoxDecoration(
                                color: camp.active
                                    ? Colors.teal.shade800
                                    : Colors.grey.shade700,
                                borderRadius: BorderRadius.circular(10),
                                border: Border.all(
                                  color: Colors.white,
                                  width: 2,
                                ),
                              ),
                              child: Column(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  const Icon(
                                    Icons.other_houses,
                                    color: Colors.white,
                                    size: 22,
                                  ),
                                  Text(
                                    camp.availableSpaces == null
                                        ? 'Not set'
                                        : '${camp.availableSpaces} free',
                                    style: const TextStyle(
                                      color: Colors.white,
                                      fontSize: 11,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ),
                      ),
                    )
                    .toList(),
              ),
              RichAttributionWidget(
                attributions: [
                  TextSourceAttribution(
                    'OpenStreetMap contributors',
                  ),
                ],
              ),
            ],
          ),
        ),
      ],
    );
  }
}
