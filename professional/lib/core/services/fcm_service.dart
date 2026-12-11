import 'package:firebase_messaging/firebase_messaging.dart';
import 'package:homigo_core/homigo_core.dart';

/// Optional FCM listener ([ADD-13]) — wrapped defensively so Spark/unconfigured
/// projects never crash or block app boot.
abstract final class FcmService {
  static Future<void> initOptional({
    void Function(RemoteMessage message)? onForegroundMessage,
  }) async {
    try {
      final FirebaseMessaging messaging = FirebaseMessaging.instance;
      await messaging.requestPermission(
        alert: true,
        badge: true,
        sound: true,
      );
      FirebaseMessaging.onMessage.listen((RemoteMessage msg) {
        HomigoConsole.instance.info(
          'FCM',
          'Foreground message: ${msg.notification?.title ?? msg.messageId ?? 'event'}',
        );
        onForegroundMessage?.call(msg);
      });
      HomigoConsole.instance.info('FCM', 'FCM listener initialized.');
    } catch (e) {
      HomigoConsole.instance.warn('FCM', 'Optional FCM init skipped: $e');
    }
  }
}
