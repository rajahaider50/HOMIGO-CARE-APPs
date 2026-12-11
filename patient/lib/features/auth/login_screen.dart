import 'dart:async';

import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:google_sign_in/google_sign_in.dart';
import 'package:homigo_core/homigo_core.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';

import '../../core/providers/app_providers.dart';

enum _AuthMethod { whatsapp, email, sms }

/// Patient Login Screen (P2 & §4.4):
/// Supports WhatsApp OTP (live + demo 123456), Email/Password (Sign In / Sign Up),
/// Google Sign-In, and SMS OTP (Coming Soon).
class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final TextEditingController _phoneCtrl = TextEditingController();
  final TextEditingController _emailCtrl = TextEditingController();
  final TextEditingController _passwordCtrl = TextEditingController();
  final GlobalKey<HomigoOtpFieldState> _otpKey =
      GlobalKey<HomigoOtpFieldState>();

  _AuthMethod _method = _AuthMethod.whatsapp;
  bool _isSignUp = false;
  bool _obscurePassword = true;
  bool _otpSent = false;
  bool _sending = false;
  bool _verifying = false;
  bool _emailBusy = false;
  bool _googleBusy = false;
  bool _otpError = false;
  bool _otpSuccess = false;
  bool _showDemoHint = false;
  String? _phoneError;
  String? _emailError;
  String? _passwordError;
  String? _otpStatusError;
  String? _authBannerError;
  String? _authRawError;
  String? _authInfoMessage;
  String _currentOtp = '';
  int _resendSeconds = 0;
  Timer? _resendTimer;

  @override
  void dispose() {
    _resendTimer?.cancel();
    _phoneCtrl.dispose();
    _emailCtrl.dispose();
    _passwordCtrl.dispose();
    super.dispose();
  }

  void _clearErrors() {
    _phoneError = null;
    _emailError = null;
    _passwordError = null;
    _otpStatusError = null;
    _authBannerError = null;
    _authRawError = null;
    _authInfoMessage = null;
  }

  void _startCooldown() {
    _resendTimer?.cancel();
    setState(() => _resendSeconds = 30);
    _resendTimer = Timer.periodic(const Duration(seconds: 1), (Timer t) {
      if (!mounted) {
        t.cancel();
        return;
      }
      if (_resendSeconds <= 1) {
        t.cancel();
        setState(() => _resendSeconds = 0);
      } else {
        setState(() => _resendSeconds--);
      }
    });
  }

  Future<void> _sendOtp() async {
    final LanguageCode lang = ref.read(languageProvider);
    final String? canonical = PhoneUtils.normalizePkPhone(_phoneCtrl.text);
    if (canonical == null) {
      setState(() {
        _phoneError = HomigoStrings.tr(lang, 'phone_invalid');
      });
      return;
    }

    setState(() {
      _clearErrors();
      _sending = true;
    });
    HomigoConsole.instance.action('Auth', 'Patient requesting WhatsApp OTP for $canonical');

    try {
      final OtpSendResponse res = await ref.read(apiClientProvider).sendOtp(
            phone: canonical,
            role: UserRole.patient.value,
          );
      if (!mounted) return;
      setState(() {
        _otpSent = true;
        _otpError = false;
        _otpSuccess = false;
        _showDemoHint = res.demoMode ||
            PhoneUtils.isDemoPhone(
              canonical,
              whitelist: ref.read(appSettingsProvider).valueOrNull?.demoPhones,
            );
      });
      _startCooldown();
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Patient sendOtp');
      if (!mounted) return;
      setState(() {
        _phoneError = ErrorMapper.localize(e, lang);
        _authBannerError = ErrorMapper.localize(e, lang);
        _authRawError = e.toString();
      });
    } finally {
      if (mounted) setState(() => _sending = false);
    }
  }

  Future<void> _verifyOtp([String? submittedCode]) async {
    final LanguageCode lang = ref.read(languageProvider);
    final String code = submittedCode ?? _currentOtp;
    if (code.length != 6 || _verifying) return;

    final String? canonical = PhoneUtils.normalizePkPhone(_phoneCtrl.text);
    if (canonical == null) return;

    setState(() {
      _verifying = true;
      _otpError = false;
      _otpStatusError = null;
      _authBannerError = null;
      _authRawError = null;
    });
    HomigoConsole.instance.action('Auth', 'Patient verifying WhatsApp OTP for $canonical');

    try {
      final OtpVerifyResponse res = await ref.read(apiClientProvider).verifyOtp(
            phone: canonical,
            code: code,
            role: UserRole.patient.value,
          );
      setState(() => _otpSuccess = true);
      await FirebaseAuth.instance.signInWithCustomToken(res.customToken);
      ref.invalidate(currentPatientProvider);
      ref.invalidate(appSettingsProvider);
      ref.invalidate(integrationsConfigProvider);
      HomigoConsole.instance.info('Auth', 'Patient OTP login succeeded (${res.uid}).');
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Patient verifyOtp');
      if (!mounted) return;
      setState(() {
        _otpError = true;
        _otpSuccess = false;
        _otpStatusError = ErrorMapper.localize(e, lang);
        _authBannerError = _otpStatusError;
        _authRawError = e.toString();
      });
    } finally {
      if (mounted) setState(() => _verifying = false);
    }
  }

  Future<void> _submitEmailAuth() async {
    final LanguageCode lang = ref.read(languageProvider);
    final String email = _emailCtrl.text.trim();
    final String password = _passwordCtrl.text;

    String? emailErr;
    String? passErr;
    if (!email.contains('@') || !email.contains('.')) {
      emailErr = HomigoStrings.tr(lang, 'email_invalid');
    }
    if (password.length < 6) {
      passErr = HomigoStrings.tr(lang, 'password_invalid');
    }
    if (emailErr != null || passErr != null) {
      setState(() {
        _emailError = emailErr;
        _passwordError = passErr;
      });
      return;
    }

    setState(() {
      _clearErrors();
      _emailBusy = true;
    });
    ref.read(authSyncInProgressProvider.notifier).state = true;
    HomigoConsole.instance.action(
      'Auth',
      'Patient ${_isSignUp ? 'sign-up' : 'sign-in'} via Email ($email)',
    );

    try {
      final UserCredential cred = _isSignUp
          ? await FirebaseAuth.instance.createUserWithEmailAndPassword(
              email: email,
              password: password,
            )
          : await FirebaseAuth.instance.signInWithEmailAndPassword(
              email: email,
              password: password,
            );
      final User? user = cred.user;
      final String? token = await user?.getIdToken();
      if (user == null || token == null || token.isEmpty) {
        throw Exception('Authentication succeeded without a session token.');
      }

      await ref.read(apiClientProvider).syncSessionRole(
            idToken: token,
            role: UserRole.patient.value,
            fullName: user.displayName,
            email: user.email ?? email,
            authProvider: 'password',
          );
      await user.getIdToken(true);
      ref.invalidate(currentPatientProvider);
      ref.invalidate(appSettingsProvider);
      ref.invalidate(integrationsConfigProvider);
      HomigoConsole.instance.info('Auth', 'Patient Email auth & role sync succeeded (${user.uid}).');
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Patient email auth');
      try {
        await FirebaseAuth.instance.signOut();
      } catch (_) {}
      if (!mounted) return;
      setState(() {
        _authBannerError = ErrorMapper.localize(e, lang);
        _authRawError = e.toString();
      });
    } finally {
      ref.read(authSyncInProgressProvider.notifier).state = false;
      if (mounted) setState(() => _emailBusy = false);
    }
  }

  Future<void> _sendPasswordReset() async {
    final LanguageCode lang = ref.read(languageProvider);
    final String email = _emailCtrl.text.trim();
    if (!email.contains('@') || !email.contains('.')) {
      setState(() => _emailError = HomigoStrings.tr(lang, 'email_invalid'));
      return;
    }
    setState(() {
      _clearErrors();
      _emailBusy = true;
    });
    try {
      await FirebaseAuth.instance.sendPasswordResetEmail(email: email);
      HomigoConsole.instance.info('Auth', 'Password reset email sent to $email');
      if (!mounted) return;
      setState(() {
        _authInfoMessage = HomigoStrings.tr(lang, 'reset_email_sent');
      });
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Password reset');
      if (!mounted) return;
      setState(() {
        _authBannerError = ErrorMapper.localize(e, lang);
        _authRawError = e.toString();
      });
    } finally {
      if (mounted) setState(() => _emailBusy = false);
    }
  }

  Future<void> _signInWithGoogle() async {
    final LanguageCode lang = ref.read(languageProvider);
    setState(() {
      _clearErrors();
      _googleBusy = true;
    });
    ref.read(authSyncInProgressProvider.notifier).state = true;
    HomigoConsole.instance.action('Auth', 'Patient starting Google Sign-In');

    try {
      final GoogleSignIn googleSignIn = GoogleSignIn(
        scopes: const <String>['email', 'profile'],
      );
      final GoogleSignInAccount? account = await googleSignIn.signIn();
      if (account == null) {
        HomigoConsole.instance.info('Auth', 'Google Sign-In cancelled by user.');
        return;
      }
      final GoogleSignInAuthentication googleAuth = await account.authentication;
      final OAuthCredential credential = GoogleAuthProvider.credential(
        accessToken: googleAuth.accessToken,
        idToken: googleAuth.idToken,
      );
      final UserCredential cred =
          await FirebaseAuth.instance.signInWithCredential(credential);
      final User? user = cred.user;
      final String? token = await user?.getIdToken();
      if (user == null || token == null || token.isEmpty) {
        throw Exception('Google sign-in returned no Firebase token.');
      }

      await ref.read(apiClientProvider).syncSessionRole(
            idToken: token,
            role: UserRole.patient.value,
            fullName: user.displayName ?? account.displayName,
            email: user.email ?? account.email,
            authProvider: 'google.com',
          );
      await user.getIdToken(true);
      ref.invalidate(currentPatientProvider);
      ref.invalidate(appSettingsProvider);
      ref.invalidate(integrationsConfigProvider);
      HomigoConsole.instance.info('Auth', 'Patient Google auth & role sync succeeded (${user.uid}).');
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Patient Google Sign-In');
      try {
        await FirebaseAuth.instance.signOut();
      } catch (_) {}
      if (!mounted) return;
      setState(() {
        _authBannerError = ErrorMapper.localize(e, lang);
        _authRawError = e.toString();
      });
    } finally {
      ref.read(authSyncInProgressProvider.notifier).state = false;
      if (mounted) setState(() => _googleBusy = false);
    }
  }

  Future<void> _copyAuthError(LanguageCode lang) async {
    final String text = _authRawError ?? _authBannerError ?? '';
    if (text.isEmpty) return;
    await Clipboard.setData(ClipboardData(text: text));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(HomigoStrings.tr(lang, 'copied'))),
    );
  }

  @override
  Widget build(BuildContext context) {
    final LanguageCode lang = ref.watch(languageProvider);
    final AppSettings settings =
        ref.watch(appSettingsProvider).valueOrNull ?? const AppSettings();
    final bool offline = ref.watch(isOfflineProvider).valueOrNull ?? false;
    final bool anyBusy = _sending || _verifying || _emailBusy || _googleBusy;

    return Scaffold(
      backgroundColor: HomigoColors.bg,
      body: SafeArea(
        child: Column(
          children: <Widget>[
            if (offline) HomigoOfflineBanner(lang: lang),
            Expanded(
              child: SingleChildScrollView(
                padding: const EdgeInsets.fromLTRB(20, 16, 20, 28),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: <Widget>[
                    Row(
                      children: <Widget>[
                        Image.asset(
                          'assets/images/homigo_logo_horizontal.png',
                          height: 40,
                          fit: BoxFit.contain,
                          semanticLabel: HomigoStrings.tr(lang, 'app_title'),
                        ),
                        const Spacer(),
                        HomigoDemoRibbon(
                          label: HomigoStrings.tr(lang, 'demo_badge'),
                        ),
                        const SizedBox(width: 8),
                        HomigoLanguageToggle(
                          current: lang,
                          onChanged: (LanguageCode next) => ref
                              .read(languageProvider.notifier)
                              .setLanguage(next),
                        ),
                      ],
                    ),
                    const SizedBox(height: 24),
                    Text(
                      _otpSent && _method == _AuthMethod.whatsapp
                          ? HomigoStrings.tr(lang, 'otp_title')
                          : HomigoStrings.tr(lang, 'greeting'),
                      style: Theme.of(context).textTheme.headlineLarge,
                    ),
                    const SizedBox(height: 6),
                    Text(
                      _otpSent && _method == _AuthMethod.whatsapp
                          ? '${HomigoStrings.tr(lang, 'otp_subtitle')} ${_phoneCtrl.text}'
                          : HomigoStrings.tr(lang, 'tagline'),
                      style: Theme.of(context).textTheme.bodyLarge?.copyWith(
                            color: HomigoColors.slate,
                          ),
                    ),
                    const SizedBox(height: 18),
                    if (!(_otpSent && _method == _AuthMethod.whatsapp)) ...<Widget>[
                      SingleChildScrollView(
                        scrollDirection: Axis.horizontal,
                        child: Row(
                          children: <Widget>[
                            HomigoFilterChip(
                              label: HomigoStrings.tr(lang, 'auth_tab_whatsapp'),
                              selected: _method == _AuthMethod.whatsapp,
                              onTap: anyBusy
                                  ? null
                                  : () => setState(() {
                                        _method = _AuthMethod.whatsapp;
                                        _clearErrors();
                                      }),
                            ),
                            const SizedBox(width: 8),
                            HomigoFilterChip(
                              label: HomigoStrings.tr(lang, 'auth_tab_email'),
                              selected: _method == _AuthMethod.email,
                              onTap: anyBusy
                                  ? null
                                  : () => setState(() {
                                        _method = _AuthMethod.email;
                                        _otpSent = false;
                                        _clearErrors();
                                      }),
                            ),
                            const SizedBox(width: 8),
                            HomigoFilterChip(
                              label:
                                  '${HomigoStrings.tr(lang, 'auth_tab_sms')} · ${HomigoStrings.tr(lang, 'coming_soon')}',
                              selected: _method == _AuthMethod.sms,
                              onTap: anyBusy
                                  ? null
                                  : () => setState(() {
                                        _method = _AuthMethod.sms;
                                        _otpSent = false;
                                        _clearErrors();
                                      }),
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(height: 14),
                    ],
                    if (_method == _AuthMethod.whatsapp) ...<Widget>[
                      if (!_otpSent) ...<Widget>[
                        HomigoCard(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: <Widget>[
                              HomigoPhoneField(
                                label: HomigoStrings.tr(lang, 'phone_label'),
                                controller: _phoneCtrl,
                                hint: HomigoStrings.tr(lang, 'phone_hint'),
                                errorText: _phoneError,
                                onChanged: (_) {
                                  if (_phoneError != null) {
                                    setState(() => _phoneError = null);
                                  }
                                },
                              ),
                              const SizedBox(height: 16),
                              HomigoPrimaryButton(
                                label: HomigoStrings.tr(lang, 'send_otp'),
                                icon: LucideIcons.messageCircle,
                                loading: _sending,
                                onPressed: offline || anyBusy ? null : _sendOtp,
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(height: 12),
                        if (settings.demoMode)
                          HomigoCard(
                            color: HomigoColors.tealTint,
                            borderColor:
                                HomigoColors.primary.withValues(alpha: 0.25),
                            onTap: () {
                              _phoneCtrl.text = '0300-1234567';
                              setState(() => _phoneError = null);
                            },
                            child: Row(
                              children: <Widget>[
                                const Icon(
                                  LucideIcons.sparkles,
                                  size: 18,
                                  color: HomigoColors.primary,
                                ),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Text(
                                    HomigoStrings.tr(lang, 'patient_demo_hint'),
                                    style: Theme.of(context)
                                        .textTheme
                                        .bodyMedium
                                        ?.copyWith(
                                          color: HomigoColors.primary,
                                          fontWeight: FontWeight.w600,
                                        ),
                                  ),
                                ),
                              ],
                            ),
                          ),
                      ] else ...<Widget>[
                        HomigoCard(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: <Widget>[
                              HomigoOtpField(
                                key: _otpKey,
                                hasError: _otpError,
                                isSuccess: _otpSuccess,
                                onChanged: (String code) {
                                  _currentOtp = code;
                                  if (_otpError) {
                                    setState(() {
                                      _otpError = false;
                                      _otpStatusError = null;
                                    });
                                  }
                                },
                                onCompleted: _verifyOtp,
                              ),
                              if (_otpStatusError != null) ...<Widget>[
                                const SizedBox(height: 12),
                                Row(
                                  children: <Widget>[
                                    const Icon(
                                      LucideIcons.circleAlert,
                                      size: 16,
                                      color: HomigoColors.error,
                                    ),
                                    const SizedBox(width: 8),
                                    Expanded(
                                      child: Text(
                                        _otpStatusError!,
                                        style: Theme.of(context)
                                            .textTheme
                                            .bodySmall
                                            ?.copyWith(color: HomigoColors.error),
                                      ),
                                    ),
                                  ],
                                ),
                              ],
                              const SizedBox(height: 16),
                              HomigoPrimaryButton(
                                label: HomigoStrings.tr(lang, 'verify'),
                                loading: _verifying,
                                onPressed: (_currentOtp.length == 6 && !offline)
                                    ? () => _verifyOtp(_currentOtp)
                                    : null,
                              ),
                              const SizedBox(height: 12),
                              Row(
                                mainAxisAlignment:
                                    MainAxisAlignment.spaceBetween,
                                children: <Widget>[
                                  TextButton(
                                    onPressed: () {
                                      _resendTimer?.cancel();
                                      setState(() {
                                        _otpSent = false;
                                        _otpError = false;
                                        _otpStatusError = null;
                                        _currentOtp = '';
                                      });
                                    },
                                    child: Text(
                                      HomigoStrings.tr(lang, 'change_number'),
                                    ),
                                  ),
                                  TextButton(
                                    onPressed: (_resendSeconds == 0 &&
                                            !offline &&
                                            !_sending)
                                        ? _sendOtp
                                        : null,
                                    child: Text(
                                      _resendSeconds > 0
                                          ? '${HomigoStrings.tr(lang, 'resend_in')} ${_resendSeconds}s'
                                          : HomigoStrings.tr(lang, 'resend_otp'),
                                    ),
                                  ),
                                ],
                              ),
                            ],
                          ),
                        ),
                        if (_showDemoHint || settings.demoMode) ...<Widget>[
                          const SizedBox(height: 12),
                          HomigoCard(
                            color: HomigoColors.accentTint,
                            borderColor:
                                HomigoColors.accent.withValues(alpha: 0.45),
                            onTap: () => _otpKey.currentState?.setCode('123456'),
                            child: Row(
                              children: <Widget>[
                                const Icon(
                                  LucideIcons.keyRound,
                                  size: 18,
                                  color: HomigoColors.onAccent,
                                ),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Text(
                                    HomigoStrings.tr(lang, 'demo_quick_fill'),
                                    style: Theme.of(context)
                                        .textTheme
                                        .labelLarge
                                        ?.copyWith(color: HomigoColors.onAccent),
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ],
                      ],
                    ] else if (_method == _AuthMethod.email) ...<Widget>[
                      HomigoCard(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: <Widget>[
                            HomigoTextField(
                              label: HomigoStrings.tr(lang, 'email_label'),
                              controller: _emailCtrl,
                              hint: HomigoStrings.tr(lang, 'email_hint'),
                              errorText: _emailError,
                              keyboardType: TextInputType.emailAddress,
                              prefixIcon: LucideIcons.mail,
                              textDirection: TextDirection.ltr,
                              onChanged: (_) {
                                if (_emailError != null) {
                                  setState(() => _emailError = null);
                                }
                              },
                            ),
                            const SizedBox(height: 14),
                            HomigoTextField(
                              label: HomigoStrings.tr(lang, 'password_label'),
                              controller: _passwordCtrl,
                              hint: HomigoStrings.tr(lang, 'password_hint'),
                              errorText: _passwordError,
                              obscureText: _obscurePassword,
                              prefixIcon: LucideIcons.lock,
                              textDirection: TextDirection.ltr,
                              suffixIcon: IconButton(
                                tooltip: _obscurePassword ? 'Show' : 'Hide',
                                onPressed: () => setState(
                                  () => _obscurePassword = !_obscurePassword,
                                ),
                                icon: Icon(
                                  _obscurePassword
                                      ? LucideIcons.eye
                                      : LucideIcons.eyeOff,
                                  size: 18,
                                  color: HomigoColors.slate,
                                ),
                              ),
                              onChanged: (_) {
                                if (_passwordError != null) {
                                  setState(() => _passwordError = null);
                                }
                              },
                            ),
                            const SizedBox(height: 16),
                            HomigoPrimaryButton(
                              label: HomigoStrings.tr(
                                lang,
                                _isSignUp ? 'sign_up_email' : 'sign_in_email',
                              ),
                              icon: LucideIcons.mail,
                              loading: _emailBusy,
                              onPressed:
                                  offline || anyBusy ? null : _submitEmailAuth,
                            ),
                            const SizedBox(height: 10),
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: <Widget>[
                                Flexible(
                                  child: TextButton(
                                    onPressed: anyBusy
                                        ? null
                                        : () => setState(() {
                                              _isSignUp = !_isSignUp;
                                              _clearErrors();
                                            }),
                                    child: Text(
                                      HomigoStrings.tr(
                                        lang,
                                        _isSignUp
                                            ? 'switch_to_signin'
                                            : 'switch_to_signup',
                                      ),
                                    ),
                                  ),
                                ),
                                if (!_isSignUp)
                                  TextButton(
                                    onPressed: offline || anyBusy
                                        ? null
                                        : _sendPasswordReset,
                                    child: Text(
                                      HomigoStrings.tr(lang, 'forgot_password'),
                                    ),
                                  ),
                              ],
                            ),
                          ],
                        ),
                      ),
                    ] else ...<Widget>[
                      HomigoCard(
                        color: HomigoColors.tealTint,
                        borderColor: HomigoColors.primary.withValues(alpha: 0.25),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: <Widget>[
                            Row(
                              children: <Widget>[
                                const Icon(
                                  LucideIcons.clock,
                                  size: 20,
                                  color: HomigoColors.primary,
                                ),
                                const SizedBox(width: 8),
                                Expanded(
                                  child: Text(
                                    HomigoStrings.tr(lang, 'sms_coming_soon_title'),
                                    style: Theme.of(context)
                                        .textTheme
                                        .titleMedium
                                        ?.copyWith(color: HomigoColors.primary),
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 8),
                            Text(
                              HomigoStrings.tr(lang, 'sms_coming_soon_body'),
                              style: Theme.of(context).textTheme.bodyMedium,
                            ),
                            const SizedBox(height: 12),
                            HomigoSecondaryButton(
                              label: HomigoStrings.tr(lang, 'auth_tab_whatsapp'),
                              icon: LucideIcons.messageCircle,
                              onPressed: () => setState(() {
                                _method = _AuthMethod.whatsapp;
                                _clearErrors();
                              }),
                            ),
                          ],
                        ),
                      ),
                    ],
                    if (_authInfoMessage != null) ...<Widget>[
                      const SizedBox(height: 12),
                      HomigoCard(
                        color: HomigoColors.successTint,
                        borderColor: HomigoColors.success.withValues(alpha: 0.35),
                        child: Row(
                          children: <Widget>[
                            const Icon(
                              LucideIcons.circleCheck,
                              size: 18,
                              color: HomigoColors.success,
                            ),
                            const SizedBox(width: 8),
                            Expanded(
                              child: Text(
                                _authInfoMessage!,
                                style: Theme.of(context).textTheme.bodySmall,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                    if (_authBannerError != null) ...<Widget>[
                      const SizedBox(height: 12),
                      HomigoCard(
                        color: HomigoColors.errorTint,
                        borderColor: HomigoColors.error.withValues(alpha: 0.35),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: <Widget>[
                            Row(
                              children: <Widget>[
                                const Icon(
                                  LucideIcons.circleAlert,
                                  size: 18,
                                  color: HomigoColors.error,
                                ),
                                const SizedBox(width: 8),
                                Expanded(
                                  child: SelectableText(
                                    _authBannerError!,
                                    style: Theme.of(context)
                                        .textTheme
                                        .bodySmall
                                        ?.copyWith(color: HomigoColors.error),
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 6),
                            Row(
                              mainAxisAlignment: MainAxisAlignment.end,
                              children: <Widget>[
                                TextButton.icon(
                                  onPressed: () => _copyAuthError(lang),
                                  icon: const Icon(LucideIcons.copy, size: 14),
                                  label: Text(HomigoStrings.tr(lang, 'copy_error')),
                                ),
                                TextButton.icon(
                                  onPressed: HomigoConsole.instance.openPanel,
                                  icon: const Icon(LucideIcons.terminal, size: 14),
                                  label: Text(HomigoStrings.tr(lang, 'open_console')),
                                ),
                              ],
                            ),
                          ],
                        ),
                      ),
                    ],
                    if (!(_otpSent && _method == _AuthMethod.whatsapp)) ...<Widget>[
                      const SizedBox(height: 16),
                      Row(
                        children: <Widget>[
                          const Expanded(child: Divider()),
                          Padding(
                            padding: const EdgeInsets.symmetric(horizontal: 12),
                            child: Text(
                              HomigoStrings.tr(lang, 'or_divider'),
                              style: Theme.of(context)
                                  .textTheme
                                  .bodySmall
                                  ?.copyWith(color: HomigoColors.slate),
                            ),
                          ),
                          const Expanded(child: Divider()),
                        ],
                      ),
                      const SizedBox(height: 14),
                      HomigoSecondaryButton(
                        label: HomigoStrings.tr(lang, 'continue_with_google'),
                        icon: LucideIcons.globe,
                        loading: _googleBusy,
                        onPressed:
                            offline || anyBusy ? null : _signInWithGoogle,
                      ),
                    ],
                    const SizedBox(height: 22),
                    HomigoDisclaimerBanner(
                      text: settings.disclaimer.resolve(lang),
                    ),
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
