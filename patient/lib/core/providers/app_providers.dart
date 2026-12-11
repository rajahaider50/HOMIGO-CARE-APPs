import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:firebase_database/firebase_database.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:homigo_core/homigo_core.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../config/app_config.dart';
import '../services/patient_repository.dart';

final Provider<SharedPreferences> sharedPrefsProvider =
    Provider<SharedPreferences>((Ref ref) {
  throw UnimplementedError('Must be overridden in main()');
});

class LanguageNotifier extends Notifier<LanguageCode> {
  static const String _prefKey = 'homigo_patient_lang';

  @override
  LanguageCode build() {
    try {
      final SharedPreferences prefs = ref.watch(sharedPrefsProvider);
      return LanguageCode.fromString(prefs.getString(_prefKey));
    } catch (e) {
      HomigoConsole.instance.warn('Language', 'Prefs read failed: $e');
      return LanguageCode.en;
    }
  }

  Future<void> setLanguage(LanguageCode lang) async {
    state = lang;
    try {
      final SharedPreferences prefs = ref.read(sharedPrefsProvider);
      await prefs.setString(_prefKey, lang.code);
      final User? user = FirebaseAuth.instance.currentUser;
      if (user != null) {
        await ref.read(patientRepositoryProvider).updateLanguage(user.uid, lang);
      }
    } catch (e) {
      HomigoConsole.instance.warn('Language', 'Language persist failed: $e');
    }
  }

  Future<void> toggle() =>
      setLanguage(state == LanguageCode.en ? LanguageCode.ur : LanguageCode.en);
}

final NotifierProvider<LanguageNotifier, LanguageCode> languageProvider =
    NotifierProvider<LanguageNotifier, LanguageCode>(LanguageNotifier.new);

class SeenOnboardingNotifier extends Notifier<bool> {
  static const String _prefKey = 'homigo_patient_seen_onboarding';

  @override
  bool build() {
    try {
      final SharedPreferences prefs = ref.watch(sharedPrefsProvider);
      return prefs.getBool(_prefKey) ?? false;
    } catch (e) {
      HomigoConsole.instance.warn('Onboarding', 'Prefs read failed: $e');
      return false;
    }
  }

  Future<void> markSeen() async {
    state = true;
    try {
      final SharedPreferences prefs = ref.read(sharedPrefsProvider);
      await prefs.setBool(_prefKey, true);
    } catch (e) {
      HomigoConsole.instance.warn('Onboarding', 'Prefs save failed: $e');
    }
  }
}

final NotifierProvider<SeenOnboardingNotifier, bool> seenOnboardingProvider =
    NotifierProvider<SeenOnboardingNotifier, bool>(SeenOnboardingNotifier.new);

final Provider<HomigoApiClient> apiClientProvider =
    Provider<HomigoApiClient>((Ref ref) {
  return HomigoApiClient(baseUrl: AppConfig.apiBaseUrl);
});

FirebaseFirestore resolvePatientFirestore() {
  final String dbId = AppConfig.firestoreDatabaseId.trim();
  if (dbId.isEmpty || dbId == '(default)') {
    return FirebaseFirestore.instance;
  }
  return FirebaseFirestore.instanceFor(app: Firebase.app(), databaseId: dbId);
}

FirebaseDatabase? resolvePatientRtdb() {
  try {
    final String explicitUrl = AppConfig.firebaseDatabaseUrl.trim();
    if (explicitUrl.isNotEmpty) {
      return FirebaseDatabase.instanceFor(
        app: Firebase.app(),
        databaseURL: explicitUrl,
      );
    }
    final String? appDbUrl = Firebase.app().options.databaseURL;
    if (appDbUrl != null && appDbUrl.trim().isNotEmpty) {
      return FirebaseDatabase.instance;
    }
    HomigoConsole.instance.warn(
      'RTDB',
      'Realtime Database URL is not set; online presence is paused until RTDB is enabled in Firebase and google-services.json includes firebase_url.',
    );
    return null;
  } catch (e, st) {
    HomigoConsole.instance.error('RTDB', e, stackTrace: st);
    return null;
  }
}

final Provider<PatientRepository> patientRepositoryProvider =
    Provider<PatientRepository>((Ref ref) {
  return PatientRepository(
    firestore: resolvePatientFirestore(),
    auth: FirebaseAuth.instance,
    rtdb: resolvePatientRtdb(),
    apiClient: ref.watch(apiClientProvider),
  );
});

final StreamProvider<bool> isOfflineProvider = StreamProvider<bool>((Ref ref) {
  return Connectivity().onConnectivityChanged.map((List<ConnectivityResult> r) {
    return r.every((ConnectivityResult item) => item == ConnectivityResult.none);
  });
});

final StreamProvider<User?> authUserProvider = StreamProvider<User?>((Ref ref) {
  return FirebaseAuth.instance.authStateChanges();
});

final StateProvider<bool> authSyncInProgressProvider =
    StateProvider<bool>((Ref ref) => false);

final StreamProvider<AppSettings> appSettingsProvider =
    StreamProvider<AppSettings>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<AppSettings>.value(const AppSettings());
  }
  return ref.watch(patientRepositoryProvider).watchAppSettings();
});

final StreamProvider<IntegrationsPublicConfig> integrationsConfigProvider =
    StreamProvider<IntegrationsPublicConfig>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<IntegrationsPublicConfig>.value(
      const IntegrationsPublicConfig(),
    );
  }
  return ref.watch(patientRepositoryProvider).watchIntegrationsConfig();
});

final StreamProvider<Patient?> currentPatientProvider =
    StreamProvider<Patient?>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<Patient?>.value(null);
  }
  return ref.watch(patientRepositoryProvider).watchOwnProfile(user.uid);
});

final StreamProvider<List<FamilyMember>> familyMembersProvider =
    StreamProvider<List<FamilyMember>>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<List<FamilyMember>>.value(const <FamilyMember>[]);
  }
  return ref.watch(patientRepositoryProvider).watchFamilyMembers(user.uid);
});

final StreamProvider<List<Professional>> approvedProfessionalsProvider =
    StreamProvider<List<Professional>>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<List<Professional>>.value(const <Professional>[]);
  }
  return ref.watch(patientRepositoryProvider).watchApprovedProfessionals();
});

final StreamProvider<List<Appointment>> patientAppointmentsProvider =
    StreamProvider<List<Appointment>>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<List<Appointment>>.value(const <Appointment>[]);
  }
  return ref.watch(patientRepositoryProvider).watchAppointments(user.uid);
});

final StreamProvider<List<AppNotification>> patientNotificationsProvider =
    StreamProvider<List<AppNotification>>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<List<AppNotification>>.value(const <AppNotification>[]);
  }
  return ref.watch(patientRepositoryProvider).watchNotifications(user.uid);
});

final StreamProvider<Map<String, bool>> onlinePresenceProvider =
    StreamProvider<Map<String, bool>>((Ref ref) {
  final User? user = ref.watch(authUserProvider).valueOrNull;
  if (user == null) {
    return Stream<Map<String, bool>>.value(const <String, bool>{});
  }
  return ref.watch(patientRepositoryProvider).watchOnlinePresence();
});

/// Search & filter handoff from Home (P4) to Professionals list (P5).
final StateProvider<String?> presetSpecialtyFilterProvider =
    StateProvider<String?>((Ref ref) => null);
final StateProvider<bool> focusSearchOnOpenProvider =
    StateProvider<bool>((Ref ref) => false);
