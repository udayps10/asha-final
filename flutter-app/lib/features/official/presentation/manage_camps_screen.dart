import 'package:flutter/material.dart';
import '../../../data/models/camp.dart';
import '../../../data/repositories/camp_repository.dart';
import '../../../core/theme/app_theme.dart';
import 'package:provider/provider.dart';
import '../../../core/app_state.dart';
import '../../../data/models/app_user.dart';
import 'camp_capacity_summary.dart';
import 'official_camp_map.dart';

class ManageCampsScreen extends StatefulWidget {
  const ManageCampsScreen({super.key});

  @override
  State<ManageCampsScreen> createState() => _ManageCampsScreenState();
}

class _ManageCampsScreenState extends State<ManageCampsScreen> {
  final CampRepository _campRepository = CampRepository();
  bool _isLoading = true;
  List<Camp> _camps = [];
  bool _showMap = false;
  String _filter = 'All';
  String? _error;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted &&
          context.read<AppState>().userProfile?.role == UserRole.official) {
        _fetchCamps();
      }
    });
  }

  Future<void> _fetchCamps() async {
    setState(() {
      _isLoading = true;
      _error = null;
    });
    try {
      final camps = await _campRepository.getAllCamps();
      if (!mounted) return;
      final cache = context.read<AppState>().syncService.camps;
      setState(() => _camps = camps);
      for (final camp in camps) {
        await cache.insertOrUpdate(camp);
      }
    } catch (e) {
      if (mounted) {
        setState(
          () => _error =
              'Could not refresh camps. Check your connection and retry.',
        );
      }
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    if (context.watch<AppState>().userProfile?.role != UserRole.official) {
      return const Scaffold(
        body: Center(
          child: Text('Camp management is restricted to officials.'),
        ),
      );
    }
    final visibleCamps = _camps
        .where(
          (camp) =>
              _filter == 'All' ||
              (_filter == 'Active' && camp.active) ||
              (_filter == 'Inactive' && !camp.active) ||
              camp.capacityStatus == _filter,
        )
        .toList();
    return Scaffold(
      appBar: AppBar(
        title: const Text('Manage Camps'),
        actions: [
          IconButton(
            tooltip: _showMap ? 'Show list' : 'Show map',
            icon: Icon(_showMap ? Icons.list : Icons.map_outlined),
            onPressed: () => setState(() => _showMap = !_showMap),
          ),
          IconButton(icon: const Icon(Icons.refresh), onPressed: _fetchCamps),
        ],
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: Row(
              children: [
                const Expanded(
                  child: Text('Capacity figures · Officials only'),
                ),
                DropdownButton<String>(
                  value: _filter,
                  items:
                      [
                            'All',
                            'Active',
                            'Inactive',
                            'Available',
                            'Nearly full',
                            'Full',
                            'Capacity not set',
                          ]
                          .map(
                            (value) => DropdownMenuItem(
                              value: value,
                              child: Text(value),
                            ),
                          )
                          .toList(),
                  onChanged: (value) => setState(() => _filter = value!),
                ),
              ],
            ),
          ),
          if (_error != null)
            Padding(
              padding: const EdgeInsets.all(12),
              child: Row(
                children: [
                  Expanded(child: Text(_error!)),
                  TextButton(
                    onPressed: _fetchCamps,
                    child: const Text('Retry'),
                  ),
                ],
              ),
            ),
          Expanded(
            child: _isLoading
                ? const Center(child: CircularProgressIndicator())
                : _showMap
                ? OfficialCampMap(camps: visibleCamps, onSelected: _openCamp)
                : _camps.isEmpty
                ? _buildEmptyState()
                : visibleCamps.isEmpty
                ? const Center(child: Text('No camps match this filter.'))
                : ListView.builder(
                    padding: const EdgeInsets.all(16),
                    itemCount: visibleCamps.length,
                    itemBuilder: (context, index) {
                      final camp = visibleCamps[index];
                      return _buildCampCard(camp);
                    },
                  ),
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton(
        onPressed: () async {
          final result = await Navigator.pushNamed(context, '/add_camp');
          if (result == true && mounted) _fetchCamps();
        },
        backgroundColor: AppTheme.primaryColor,
        child: const Icon(Icons.add, color: Colors.white),
      ),
    );
  }

  Widget _buildEmptyState() {
    return Center(
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(Icons.location_on_outlined, size: 64, color: Colors.grey[400]),
          const SizedBox(height: 16),
          const Text(
            'No camps found',
            style: TextStyle(
              fontSize: 18,
              fontWeight: FontWeight.bold,
              color: Colors.grey,
            ),
          ),
          const SizedBox(height: 8),
          const Text('Tap the + button to add a new camp.'),
        ],
      ),
    );
  }

  Widget _buildCampCard(Camp camp) {
    return Card(
      margin: const EdgeInsets.only(bottom: 16),
      child: ListTile(
        contentPadding: const EdgeInsets.all(16),
        title: Text(
          camp.name,
          style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 18),
        ),
        subtitle: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const SizedBox(height: 8),
            Row(
              children: [
                const Icon(Icons.place, size: 16, color: Colors.grey),
                const SizedBox(width: 4),
                Expanded(child: Text(camp.locationName)),
              ],
            ),
            const SizedBox(height: 4),
            Row(
              children: [
                const Icon(Icons.person, size: 16, color: Colors.grey),
                const SizedBox(width: 4),
                Expanded(child: Text(camp.officerName)),
              ],
            ),
            const SizedBox(height: 8),
            CampCapacitySummary(camp: camp),
            const SizedBox(height: 8),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              decoration: BoxDecoration(
                color: camp.active ? Colors.green[50] : Colors.grey[100],
                borderRadius: BorderRadius.circular(4),
                border: Border.all(
                  color: camp.active ? Colors.green[200]! : Colors.grey[300]!,
                ),
              ),
              child: Text(
                camp.active ? 'ACTIVE' : 'INACTIVE',
                style: TextStyle(
                  fontSize: 10,
                  fontWeight: FontWeight.bold,
                  color: camp.active ? Colors.green[800] : Colors.grey[600],
                ),
              ),
            ),
          ],
        ),
        trailing: const Icon(Icons.chevron_right),
        onTap: () => _openCamp(camp),
      ),
    );
  }

  Future<void> _openCamp(Camp camp) async {
    final result = await Navigator.pushNamed(
      context,
      '/camp_details',
      arguments: camp,
    );
    if (result == true && mounted) _fetchCamps();
  }
}
