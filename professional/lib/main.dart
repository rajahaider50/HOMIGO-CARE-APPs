import 'dart:async';

import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:homigo_core/homigo_core.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'core/config/app_config.dart';
import 'core/providers/app_providers.dart';
import 'core/router/app_router.dart';
import 'core/services/fcm_service.dart';

void main() {
  runZonedGuarded<Future<void>>(
    () async {
      WidgetsFlutterBinding.ensureInitialized();

      FlutterError.onError = (FlutterErrorDetails details) {
        FlutterError.presentError(details);
        HomigoConsole.instance.reportFatal(
          details.exception,
          details.stack ?? StackTrace.current,
          source: 'FlutterError',
          details: details.context?.toDescription(),
        );
      };

      PlatformDispatcher.instance.onError = (Object error, StackTrace stack) {
        HomigoConsole.instance.reportFatal(
          error,
          stack,
          source: 'PlatformError',
        );
        return true;
      };

      ErrorWidget.builder = (FlutterErrorDetails details) {
        return HomigoCrashScreen(
          title: 'Homigo Care Pro · UI Render Error',
          message: details.exceptionAsString(),
          details: details.context?.toDescription(),
          stackTrace: details.stack?.toString(),
          onOpenConsole: () => HomigoConsole.instance.openPanel(),
        );
      };

      await SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
      SystemChrome.setSystemUIOverlayStyle(
        const SystemUiOverlayStyle(
          statusBarColor: Colors.transparent,
          statusBarIconBrightness: Brightness.dark,
          systemNavigationBarColor: Colors.transparent,
          systemNavigationBarIconBrightness: Brightness.dark,
        ),
      );

      final SharedPreferences prefs = await SharedPreferences.getInstance();
      HomigoConsole.instance.info(
        'Boot',
        'Professional App starting · API=${AppConfig.apiBaseUrl} · DB=${AppConfig.firestoreDatabaseId}',
      );

      String? firebaseInitError;
      String? firebaseInitStack;
      try {
        await Firebase.initializeApp();
        HomigoConsole.instance.info('Firebase', 'Firebase.initializeApp() succeeded.');
        try {
          resolveProFirestore().settings = const Settings(
            persistenceEnabled: true,
          );
          HomigoConsole.instance.info(
            'Firestore',
            'Persistence enabled (${AppConfig.firestoreDatabaseId}).',
          );
        } catch (e, st) {
          HomigoConsole.instance.warn(
            'Firestore',
            'Firestore settings configuration skipped: $e',
          );
          HomigoConsole.instance.error('Firestore', e, stackTrace: st);
        }
        await FcmService.initOptional();
      } catch (e, st) {
        firebaseInitError = e.toString();
        firebaseInitStack = st.toString();
        HomigoConsole.instance.error(
          'FirebaseInit',
          e,
          stackTrace: st,
          details: 'Firebase.initializeApp() failed at launch',
        );
      }

      runApp(
        ProviderScope(
          overrides: <Override>[
            sharedPrefsProvider.overrideWithValue(prefs),
          ],
          child: HomigoProfessionalApp(
            firebaseInitError: firebaseInitError,
            firebaseInitStack: firebaseInitStack,
          ),
        ),
      );
    },
    (Object error, StackTrace stack) {
      HomigoConsole.instance.reportFatal(
        error,
        stack,
        source: 'UncaughtZoneError',
      );
    },
  );
}

class HomigoProfessionalApp extends ConsumerWidget {
  const HomigoProfessionalApp({
    super.key,
    this.firebaseInitError,
    this.firebaseInitStack,
  });

  final String? firebaseInitError;
  final String? firebaseInitStack;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final LanguageCode lang = ref.watch(languageProvider);
    final Locale locale = Locale(lang.code);

    if (firebaseInitError != null) {
      return MaterialApp(
        debugShowCheckedModeBanner: false,
        title: 'Homigo Care Pro',
        theme: HomigoTheme.light(locale: locale),
        home: HomigoCrashScreen(
          title: 'Homigo Care Pro · Firebase Initialization Error',
          message: firebaseInitError!,
          details:
              'Ensure professional/android/app/google-services.json matches pk.homigocare.professional and your Firebase project.',
          stackTrace: firebaseInitStack,
          onOpenConsole: () => HomigoConsole.instance.openPanel(),
        ),
      );
    }

    final router = ref.watch(appRouterProvider);

    return MaterialApp.router(
      debugShowCheckedModeBanner: false,
      title: 'Homigo Care Pro',
      locale: locale,
      supportedLocales: const <Locale>[
        Locale('en'),
        Locale('ur'),
      ],
      localizationsDelegates: const <LocalizationsDelegate<dynamic>>[
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      theme: HomigoTheme.light(locale: locale),
      routerConfig: router,
      builder: (BuildContext context, Widget? child) {
        return Directionality(
          textDirection:
              lang == LanguageCode.ur ? TextDirection.rtl : TextDirection.ltr,
          child: HomigoConsoleOverlay(
            appLabel: 'Homigo Care Pro',
            child: child ?? const SizedBox.shrink(),
          ),
        );
      },
    );
  }
}
