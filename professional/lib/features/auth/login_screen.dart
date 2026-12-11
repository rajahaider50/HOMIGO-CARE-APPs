import 'dart:async';

import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:google_sign_in/google_sign_in.dart';
import 'package:homigo_core/homigo_core.dart';
import 'package:lucide_icons_flutter/lucide_icons.dart';

import '../../core/providers/app_providers.dart';

enum _ProAuthMethod { whatsapp, email, sms }

/// Professional Login Screen (D1):
/// Supports WhatsApp OTP (live + demo), Email/Password, Google Sign-In,
/// and SMS OTP (Coming Soon), enforcing `role: 'professional'`.
class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final TextEditingController _phoneController = TextEditingController();
  final TextEditingController _emailController = TextEditingController();
  final TextEditingController _passwordController = TextEditingController();
  final GlobalKey<HomigoOtpFieldState> _otpKey = GlobalKey<HomigoOtpFieldState>();

  _ProAuthMethod _method = _ProAuthMethod.whatsapp;
  bool _isSignUp = false;
  bool _obscurePassword = true;
  bool _otpStep = false;
  bool _sendingOtp = false;
  bool _verifying = false;
  bool _emailBusy = false;
  bool _googleBusy = false;
  bool _otpErrorState = false;
  bool _otpSuccessState = false;
  bool _demoHintActive = true;
  int _resendSeconds = 0;
  String _otpCode = '';
  String? _errorMessage;
  String? _rawErrorMessage;
  String? _infoMessage;
  Timer? _resendTimer;

  @override
  void dispose() {
    _resendTimer?.cancel();
    _phoneController.dispose();
    _emailController.dispose();
    _passwordController.dispose();
    super.dispose();
  }

  void _clearMessages() {
    _errorMessage = null;
    _rawErrorMessage = null;
    _infoMessage = null;
    _otpErrorState = false;
  }

  void _startResendCooldown() {
    _resendTimer?.cancel();
    setState(() => _resendSeconds = 30);
    _resendTimer = Timer.periodic(const Duration(seconds: 1), (Timer timer) {
      if (!mounted) {
        timer.cancel();
        return;
      }
      if (_resendSeconds <= 1) {
        timer.cancel();
        setState(() => _resendSeconds = 0);
      } else {
        setState(() => _resendSeconds -= 1);
      }
    });
  }

  Future<void> _routeAfterSignIn(
    String uid, {
    required bool isNewUser,
    required String fallbackStatus,
  }) async {
    ref.invalidate(currentProfessionalProvider);
    ref.invalidate(appSettingsProvider);
    ref.invalidate(integrationsConfigProvider);
    await Future<void>.delayed(const Duration(milliseconds: 220));
    if (!mounted) return;

    final DocumentSnapshot<Map<String, dynamic>> snap =
        await resolveProFirestore().collection('professionals').doc(uid).get();

    if (!mounted) return;
    final String status =
        (snap.data()?['status'] as String?) ?? fallbackStatus;
    final String fullName = (snap.data()?['fullName'] as String?) ?? '';

    if (isNewUser || status == 'DRAFT' || fullName.trim().isEmpty) {
      context.go('/register');
    } else if (status == 'APPROVED') {
      context.go('/dashboard');
    } else {
      context.go('/status');
    }
  }

  Future<void> _sendOtp() async {
    final LanguageCode lang = ref.read(languageProvider);
    if (ref.read(isOfflineProvider).valueOrNull == true) {
      setState(() =>
          _errorMessage = HomigoStrings.tr(lang, 'offline_action_disabled'));
      return;
    }

    final String? normalized = PhoneUtils.normalizePkPhone(_phoneController.text);
    if (normalized == null) {
      setState(() => _errorMessage = HomigoStrings.tr(lang, 'phone_invalid'));
      return;
    }

    setState(() {
      _sendingOtp = true;
      _clearMessages();
    });
    HomigoConsole.instance
        .action('Auth', 'Professional requesting WhatsApp OTP for $normalized');

    try {
      final OtpSendResult res = await ref.read(apiClientProvider).sendOtp(
            phone: normalized,
            role: 'professional',
          );
      if (!mounted) return;
      setState(() {
        _otpStep = true;
        _demoHintActive = res.demo;
      });
      _startResendCooldown();
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Pro sendOtp');
      if (!mounted) return;
      setState(() {
        _errorMessage = ErrorMapper.localize(e, lang);
        _rawErrorMessage = e.toString();
      });
    } finally {
      if (mounted) setState(() => _sendingOtp = false);
    }
  }

  Future<void> _verifyOtp([String? submittedCode]) async {
    final LanguageCode lang = ref.read(languageProvider);
    final String code = (submittedCode ?? _otpCode).trim();
    if (code.length != 6) {
      setState(() {
        _otpErrorState = true;
        _errorMessage = HomigoStrings.tr(lang, 'otp_invalid');
      });
      return;
    }

    final String? normalized = PhoneUtils.normalizePkPhone(_phoneController.text);
    if (normalized == null) return;

    setState(() {
      _verifying = true;
      _clearMessages();
    });
    HomigoConsole.instance
        .action('Auth', 'Professional verifying WhatsApp OTP for $normalized');

    try {
      final OtpVerifyResult res = await ref.read(apiClientProvider).verifyOtp(
            phone: normalized,
            code: code,
            role: 'professional',
          );

      if (res.role != 'professional') {
        throw ApiException(
          code: 'ROLE_MISMATCH',
          message: 'Account role mismatch.',
        );
      }

      setState(() => _otpSuccessState = true);
      await FirebaseAuth.instance.signInWithCustomToken(res.customToken);
      HomigoConsole.instance.info('Auth', 'Pro OTP login succeeded (${res.uid}).');
      await _routeAfterSignIn(
        res.uid,
        isNewUser: res.isNewUser,
        fallbackStatus: res.status,
      );
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Pro verifyOtp');
      if (!mounted) return;
      setState(() {
        _otpSuccessState = false;
        _otpErrorState = true;
        _errorMessage = ErrorMapper.localize(e, lang);
        _rawErrorMessage = e.toString();
      });
    } finally {
      if (mounted) setState(() => _verifying = false);
    }
  }

  Future<void> _submitEmailAuth() async {
    final LanguageCode lang = ref.read(languageProvider);
    final String email = _emailController.text.trim();
    final String password = _passwordController.text;
    if (!email.contains('@') || !email.contains('.')) {
      setState(() => _errorMessage = HomigoStrings.tr(lang, 'email_invalid'));
      return;
    }
    if (password.length < 6) {
      setState(() => _errorMessage = HomigoStrings.tr(lang, 'password_invalid'));
      return;
    }

    setState(() {
      _clearMessages();
      _emailBusy = true;
    });
    ref.read(authSyncInProgressProvider.notifier).state = true;
    HomigoConsole.instance.action(
      'Auth',
      'Pro ${_isSignUp ? 'sign-up' : 'sign-in'} via Email ($email)',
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

      final SessionRoleResult session =
          await ref.read(apiClientProvider).syncSessionRole(
                idToken: token,
                role: 'professional',
                fullName: user.displayName,
                email: user.email ?? email,
                authProvider: 'password',
              );
      await user.getIdToken(true);
      HomigoConsole.instance.info('Auth', 'Pro Email auth succeeded (${user.uid}).');
      await _routeAfterSignIn(
        user.uid,
        isNewUser: session.isNewUser,
        fallbackStatus: session.status,
      );
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Pro email auth');
      try {
        await FirebaseAuth.instance.signOut();
      } catch (_) {}
      if (!mounted) return;
      setState(() {
        _errorMessage = ErrorMapper.localize(e, lang);
        _rawErrorMessage = e.toString();
      });
    } finally {
      ref.read(authSyncInProgressProvider.notifier).state = false;
      if (mounted) setState(() => _emailBusy = false);
    }
  }

  Future<void> _sendPasswordReset() async {
    final LanguageCode lang = ref.read(languageProvider);
    final String email = _emailController.text.trim();
    if (!email.contains('@') || !email.contains('.')) {
      setState(() => _errorMessage = HomigoStrings.tr(lang, 'email_invalid'));
      return;
    }
    setState(() {
      _clearMessages();
      _emailBusy = true;
    });
    try {
      await FirebaseAuth.instance.sendPasswordResetEmail(email: email);
      HomigoConsole.instance.info('Auth', 'Password reset email sent to $email');
      if (!mounted) return;
      setState(() => _infoMessage = HomigoStrings.tr(lang, 'reset_email_sent'));
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Pro password reset');
      if (!mounted) return;
      setState(() {
        _errorMessage = ErrorMapper.localize(e, lang);
        _rawErrorMessage = e.toString();
      });
    } finally {
      if (mounted) setState(() => _emailBusy = false);
    }
  }

  Future<void> _signInWithGoogle() async {
    final LanguageCode lang = ref.read(languageProvider);
    setState(() {
      _clearMessages();
      _googleBusy = true;
    });
    ref.read(authSyncInProgressProvider.notifier).state = true;
    HomigoConsole.instance.action('Auth', 'Pro starting Google Sign-In');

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

      final SessionRoleResult session =
          await ref.read(apiClientProvider).syncSessionRole(
                idToken: token,
                role: 'professional',
                fullName: user.displayName ?? account.displayName,
                email: user.email ?? account.email,
                authProvider: 'google.com',
              );
      await user.getIdToken(true);
      HomigoConsole.instance.info('Auth', 'Pro Google auth succeeded (${user.uid}).');
      await _routeAfterSignIn(
        user.uid,
        isNewUser: session.isNewUser,
        fallbackStatus: session.status,
      );
    } catch (e, st) {
      HomigoConsole.instance.error('Auth', e, stackTrace: st, details: 'Pro Google Sign-In');
      try {
        await FirebaseAuth.instance.signOut();
      } catch (_) {}
      if (!mounted) return;
      setState(() {
        _errorMessage = ErrorMapper.localize(e, lang);
        _rawErrorMessage = e.toString();
      });
    } finally {
      ref.read(authSyncInProgressProvider.notifier).state = false;
      if (mounted) setState(() => _googleBusy = false);
    }
  }

  Future<void> _copyAuthError(LanguageCode lang) async {
    final String text = _rawErrorMessage ?? _errorMessage ?? '';
    if (text.isEmpty) return;
    await Clipboard.setData(ClipboardData(text: text));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(HomigoStrings.tr(lang, 'copied'))),
    );
  }

  void _selectDemoNumber(String formatted) {
    setState(() {
      _phoneController.text = formatted;
      _clearMessages();
    });
  }

  @override
  Widget build(BuildContext context) {
    final LanguageCode lang = ref.watch(languageProvider);
    final bool isOffline = ref.watch(isOfflineProvider).valueOrNull ?? false;
    final AppSettings settings =
        ref.watch(appSettingsProvider).valueOrNull ?? const AppSettings();
    final bool anyBusy =
        _sendingOtp || _verifying || _emailBusy || _googleBusy;

    return Scaffold(
      backgroundColor: HomigoColors.bg,
      body: SafeArea(
        child: Column(
          children: <Widget>[
            if (isOffline) HomigoOfflineBanner(lang: lang),
            Expanded(
              child: SingleChildScrollView(
                padding: const EdgeInsets.all(HomigoSpacing.screenGutter),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: <Widget>[
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: <Widget>[
                        HomigoDemoRibbon(
                          label:
                              '${HomigoStrings.tr(lang, 'demo_badge')} · ${HomigoStrings.tr(lang, 'app_title_pro')}',
                        ),
                        HomigoLanguageToggle(
                          current: lang,
                          onChanged: (LanguageCode next) => ref
                              .read(languageProvider.notifier)
                              .setLanguage(next),
                        ),
                      ],
                    ),
                    const SizedBox(height: 18),
                    Center(
                      child: Container(
                        padding: const EdgeInsets.all(14),
                        decoration: BoxDecoration(
                          color: HomigoColors.surface,
                          borderRadius: BorderRadius.circular(24),
                          boxShadow: HomigoSpacing.shadowSm,
                        ),
                        child: Image.asset(
                          'assets/images/homigo_logo_stacked.png',
                          width: 96,
                          height: 96,
                        ),
                      ),
                    ),
                    const SizedBox(height: 14),
                    Text(
                      HomigoStrings.tr(lang, 'tagline'),
                      textAlign: TextAlign.center,
                      style: Theme.of(context).textTheme.titleMedium?.copyWith(
                            color: HomigoColors.primary,
                          ),
                    ),
                    const SizedBox(height: 18),
                    if (!(_otpStep && _method == _ProAuthMethod.whatsapp)) ...<Widget>[
                      SingleChildScrollView(
                        scrollDirection: Axis.horizontal,
                        child: Row(
                          children: <Widget>[
                            HomigoFilterChip(
                              label: HomigoStrings.tr(lang, 'auth_tab_whatsapp'),
                              selected: _method == _ProAuthMethod.whatsapp,
                              onTap: anyBusy
                                  ? null
                                  : () => setState(() {
                                        _method = _ProAuthMethod.whatsapp;
                                        _clearMessages();
                                      }),
                            ),
                            const SizedBox(width: 8),
                            HomigoFilterChip(
                              label: HomigoStrings.tr(lang, 'auth_tab_email'),
                              selected: _method == _ProAuthMethod.email,
                              onTap: anyBusy
                                  ? null
                                  : () => setState(() {
                                        _method = _ProAuthMethod.email;
                                        _otpStep = false;
                                        _clearMessages();
                                      }),
                            ),
                            const SizedBox(width: 8),
                            HomigoFilterChip(
                              label:
                                  '${HomigoStrings.tr(lang, 'auth_tab_sms')} · ${HomigoStrings.tr(lang, 'coming_soon')}',
                              selected: _method == _ProAuthMethod.sms,
                              onTap: anyBusy
                                  ? null
                                  : () => setState(() {
                                        _method = _ProAuthMethod.sms;
                                        _otpStep = false;
                                        _clearMessages();
                                      }),
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(height: 12),
                    ],
                    HomigoCard(
                      padding: const EdgeInsets.all(20),
                      child: switch (_method) {
                        _ProAuthMethod.whatsapp => AnimatedSwitcher(
                            duration: HomigoMotion.base,
                            child: !_otpStep
                                ? _buildPhoneForm(lang, settings, isOffline, anyBusy)
                                : _buildOtpForm(lang, settings, isOffline),
                          ),
                        _ProAuthMethod.email =>
                          _buildEmailForm(lang, isOffline, anyBusy),
                        _ProAuthMethod.sms => _buildSmsComingSoon(lang),
                      },
                    ),
                    if (_infoMessage != null) ...<Widget>[
                      const SizedBox(height: 12),
                      HomigoCard(
                        color: HomigoColors.successTint,
                        borderColor: HomigoColors.success.withValues(alpha: 0.35),
                        child: Text(
                          _infoMessage!,
                          style: Theme.of(context).textTheme.bodySmall,
                        ),
                      ),
                    ],
                    if (_errorMessage != null && !_otpStep) ...<Widget>[
                      const SizedBox(height: 12),
                      HomigoCard(
                        color: HomigoColors.errorTint,
                        borderColor: HomigoColors.error.withValues(alpha: 0.35),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: <Widget>[
                            SelectableText(
                              _errorMessage!,
                              style: Theme.of(context)
                                  .textTheme
                                  .bodySmall
                                  ?.copyWith(color: HomigoColors.error),
                            ),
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
                    if (!(_otpStep && _method == _ProAuthMethod.whatsapp)) ...<Widget>[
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
                            isOffline || anyBusy ? null : _signInWithGoogle,
                      ),
                    ],
                    const SizedBox(height: 18),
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

  Widget _buildPhoneForm(
    LanguageCode lang,
    AppSettings settings,
    bool isOffline,
    bool anyBusy,
  ) {
    return Column(
      key: const ValueKey<String>('phone_step'),
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: <Widget>[
        HomigoPhoneField(
          label: HomigoStrings.tr(lang, 'phone_label'),
          controller: _phoneController,
          hint: HomigoStrings.tr(lang, 'phone_hint'),
          // The validation message is rendered in the shared error card below;
          // keeping it out of the field prevents duplicate text and preserves
          // the copy/console actions for auth errors.
          errorText: _errorMessage == HomigoStrings.tr(lang, 'phone_invalid')
              ? null
              : _errorMessage,
          onChanged: (_) {
            if (_errorMessage != null) {
              setState(() => _clearMessages());
            }
          },
        ),
        const SizedBox(height: 14),
        if (settings.demoMode) ...<Widget>[
          Text(
            HomigoStrings.tr(lang, 'demo_account_hint'),
            style: Theme.of(context).textTheme.bodySmall,
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: <Widget>[
              HomigoFilterChip(
                label: '0301-7654321 (Approved)',
                selected: _phoneController.text == '0301-7654321',
                onTap: () => _selectDemoNumber('0301-7654321'),
              ),
              HomigoFilterChip(
                label: '0302-1112223 (Pending)',
                selected: _phoneController.text == '0302-1112223',
                onTap: () => _selectDemoNumber('0302-1112223'),
              ),
            ],
          ),
          const SizedBox(height: 16),
        ],
        HomigoPrimaryButton(
          label: HomigoStrings.tr(lang, 'send_otp'),
          icon: LucideIcons.messageCircle,
          loading: _sendingOtp,
          onPressed: isOffline || anyBusy ? null : _sendOtp,
        ),
      ],
    );
  }

  Widget _buildEmailForm(
    LanguageCode lang,
    bool isOffline,
    bool anyBusy,
  ) {
    return Column(
      key: const ValueKey<String>('email_step'),
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: <Widget>[
        HomigoTextField(
          label: HomigoStrings.tr(lang, 'email_label'),
          controller: _emailController,
          hint: HomigoStrings.tr(lang, 'email_hint'),
          keyboardType: TextInputType.emailAddress,
          prefixIcon: LucideIcons.mail,
          textDirection: TextDirection.ltr,
          onChanged: (_) {
            if (_errorMessage != null) setState(() => _clearMessages());
          },
        ),
        const SizedBox(height: 12),
        HomigoTextField(
          label: HomigoStrings.tr(lang, 'password_label'),
          controller: _passwordController,
          hint: HomigoStrings.tr(lang, 'password_hint'),
          obscureText: _obscurePassword,
          prefixIcon: LucideIcons.lock,
          textDirection: TextDirection.ltr,
          suffixIcon: IconButton(
            tooltip: _obscurePassword ? 'Show' : 'Hide',
            onPressed: () =>
                setState(() => _obscurePassword = !_obscurePassword),
            icon: Icon(
              _obscurePassword ? LucideIcons.eye : LucideIcons.eyeOff,
              size: 18,
              color: HomigoColors.slate,
            ),
          ),
          onChanged: (_) {
            if (_errorMessage != null) setState(() => _clearMessages());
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
          onPressed: isOffline || anyBusy ? null : _submitEmailAuth,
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
                          _clearMessages();
                        }),
                child: Text(
                  HomigoStrings.tr(
                    lang,
                    _isSignUp ? 'switch_to_signin' : 'switch_to_signup',
                  ),
                ),
              ),
            ),
            if (!_isSignUp)
              TextButton(
                onPressed: isOffline || anyBusy ? null : _sendPasswordReset,
                child: Text(HomigoStrings.tr(lang, 'forgot_password')),
              ),
          ],
        ),
      ],
    );
  }

  Widget _buildSmsComingSoon(LanguageCode lang) {
    return Column(
      key: const ValueKey<String>('sms_soon'),
      crossAxisAlignment: CrossAxisAlignment.stretch,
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
        const SizedBox(height: 14),
        HomigoSecondaryButton(
          label: HomigoStrings.tr(lang, 'auth_tab_whatsapp'),
          icon: LucideIcons.messageCircle,
          onPressed: () => setState(() {
            _method = _ProAuthMethod.whatsapp;
            _clearMessages();
          }),
        ),
      ],
    );
  }

  Widget _buildOtpForm(
    LanguageCode lang,
    AppSettings settings,
    bool isOffline,
  ) {
    return Column(
      key: const ValueKey<String>('otp_step'),
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: <Widget>[
        Text(
          HomigoStrings.tr(lang, 'otp_title'),
          style: Theme.of(context).textTheme.titleLarge,
        ),
        const SizedBox(height: 6),
        Wrap(
          spacing: 6,
          children: <Widget>[
            Text(
              HomigoStrings.tr(lang, 'otp_subtitle'),
              style: Theme.of(context).textTheme.bodyMedium,
            ),
            Directionality(
              textDirection: TextDirection.ltr,
              child: Text(
                PhoneUtils.normalizePkPhone(_phoneController.text) ??
                    _phoneController.text,
                style: HomigoTypography.tabular.copyWith(
                  fontWeight: FontWeight.w700,
                  color: HomigoColors.primary,
                ),
              ),
            ),
          ],
        ),
        const SizedBox(height: 16),
        if (_demoHintActive || settings.demoMode) ...<Widget>[
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
            decoration: BoxDecoration(
              color: HomigoColors.tealTint,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: HomigoColors.primary.withValues(alpha: 0.25)),
            ),
            child: Row(
              children: <Widget>[
                const Icon(
                  LucideIcons.sparkles,
                  size: 18,
                  color: HomigoColors.primary,
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    HomigoStrings.tr(lang, 'demo_otp_box'),
                    style: Theme.of(context).textTheme.labelLarge?.copyWith(
                          color: HomigoColors.primary,
                        ),
                  ),
                ),
                TextButton(
                  onPressed: () {
                    _otpKey.currentState?.setCode('123456');
                  },
                  child: Text(HomigoStrings.tr(lang, 'verify')),
                ),
              ],
            ),
          ),
          const SizedBox(height: 16),
        ],
        HomigoOtpField(
          key: _otpKey,
          hasError: _otpErrorState,
          isSuccess: _otpSuccessState,
          onChanged: (String code) {
            setState(() {
              _otpCode = code;
              _otpErrorState = false;
              _errorMessage = null;
            });
          },
          onCompleted: (String code) => _verifyOtp(code),
        ),
        if (_errorMessage != null) ...<Widget>[
          const SizedBox(height: 10),
          Row(
            children: <Widget>[
              const Icon(
                LucideIcons.circleAlert,
                size: 16,
                color: HomigoColors.error,
              ),
              const SizedBox(width: 6),
              Expanded(
                child: Text(
                  _errorMessage!,
                  style: Theme.of(context)
                      .textTheme
                      .bodySmall
                      ?.copyWith(color: HomigoColors.error),
                ),
              ),
            ],
          ),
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
        const SizedBox(height: 18),
        HomigoPrimaryButton(
          label: HomigoStrings.tr(lang, 'verify'),
          icon: LucideIcons.shieldCheck,
          loading: _verifying,
          onPressed: isOffline ? null : () => _verifyOtp(),
        ),
        const SizedBox(height: 12),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: <Widget>[
            TextButton.icon(
              onPressed: _verifying
                  ? null
                  : () {
                      setState(() {
                        _otpStep = false;
                        _clearMessages();
                      });
                    },
              icon: const Icon(LucideIcons.pencil, size: 16),
              label: Text(HomigoStrings.tr(lang, 'change_number')),
            ),
            TextButton(
              onPressed: _resendSeconds > 0 || _sendingOtp || isOffline
                  ? null
                  : _sendOtp,
              child: Text(
                _resendSeconds > 0
                    ? '${HomigoStrings.tr(lang, 'resend_in')} ${_resendSeconds}s'
                    : HomigoStrings.tr(lang, 'resend_otp'),
              ),
            ),
          ],
        ),
      ],
    );
  }
}
