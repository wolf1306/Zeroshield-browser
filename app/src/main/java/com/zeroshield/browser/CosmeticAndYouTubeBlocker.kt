package com.zeroshield.browser

object CosmeticAndYouTubeBlocker {

    val INJECTION_SCRIPT: String = """
        (function() {
            if (window.__zeroShieldInjected) return;
            window.__zeroShieldInjected = true;

            const styleId = '__zeroshield_cosmetic_css';
            if (!document.getElementById(styleId)) {
                const style = document.createElement('style');
                style.id = styleId;
                style.textContent = `
                    ins.adsbygoogle,
                    .adsbygoogle,
                    [id^="google_ads_"],
                    [id^="div-gpt-ad"],
                    [class*="ad-banner"],
                    [class*="ad_banner"],
                    [class*="sponsored-content"],
                    [data-ad-slot],
                    [data-google-query-id],
                    .result--ad,
                    .result--ad--wrapper,
                    .badge--ad,
                    [data-testid="ad"],
                    [data-testid="sponsored"],
                    .ad--wrapper,
                    .module--ads,
                    #ads,
                    .results--ads,
                    ytd-ad-slot-renderer,
                    ytd-banner-promo-renderer,
                    ytd-statement-banner-renderer,
                    ytd-in-feed-ad-layout-renderer,
                    ytd-promoted-sparkles-web-renderer,
                    ytd-display-ad-renderer,
                    ytd-companion-slot-renderer,
                    ytm-promoted-sparkles-web-renderer,
                    ytm-companion-slot-renderer,
                    #player-ads,
                    #masthead-ad,
                    .ytp-ad-module,
                    .ytp-ad-overlay-container,
                    .ytp-ad-text-overlay,
                    .ytd-merch-shelf-renderer {
                        display: none !important;
                        visibility: hidden !important;
                        height: 0 !important;
                        max-height: 0 !important;
                        pointer-events: none !important;
                    }
                `;
                (document.head || document.documentElement).appendChild(style);
            }

            const isYouTube = /(^|\.)youtube\.com$/.test(location.hostname);
            if (!isYouTube) return;

            function skipYouTubeAds() {
                try {
                    const player = document.querySelector('#movie_player, .html5-video-player');
                    const video = document.querySelector('video.html5-main-video, video');

                    if (player && (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting'))) {
                        if (video) {
                            video.muted = true;
                            if (isFinite(video.duration) && video.duration > 0) {
                                video.currentTime = video.duration;
                            }
                        }
                    }

                    const skipSelectors = [
                        '.ytp-ad-skip-button',
                        '.ytp-ad-skip-button-modern',
                        '.ytp-skip-ad-button',
                        'button.ytp-ad-skip-button-modern',
                        '.ytp-ad-overlay-close-button'
                    ];
                    for (const sel of skipSelectors) {
                        const btn = document.querySelector(sel);
                        if (btn && btn.offsetParent !== null) {
                            btn.click();
                        }
                    }

                    const enforcement = document.querySelector('ytd-enforcement-message-view-model');
                    if (enforcement) {
                        const dialog = enforcement.closest('tp-yt-paper-dialog');
                        if (dialog) dialog.remove();
                    }
                } catch (e) {}
            }

            skipYouTubeAds();
            setInterval(skipYouTubeAds, 350);

            const observer = new MutationObserver(skipYouTubeAds);
            observer.observe(document.documentElement, {
                childList: true,
                subtree: true,
                attributes: true,
                attributeFilter: ['class']
            });
        })();
    """.trimIndent()
}
