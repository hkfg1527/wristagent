# SOURCE https://developer.android.com/training/wearables/versions/latest
# FETCHED 2026-12-05T10:16:51Z VIA md.txt










<!doctype html>
<html 
      lang="en"
      dir="ltr">
  <head>
    <meta name="google-signin-client-id" content="721724668570-nbkv1cfusk7kk4eni4pjvepaus73b13t.apps.googleusercontent.com"><meta name="google-signin-scope"
          content="profile email https://www.googleapis.com/auth/developerprofiles https://www.googleapis.com/auth/developerprofiles.award https://www.googleapis.com/auth/devprofiles.full_control.firstparty"><meta property="og:site_name" content="Android Developers">
    <meta property="og:type" content="website"><meta name="theme-color" content="#34a853"><meta charset="utf-8">
    <meta content="IE=Edge" http-equiv="X-UA-Compatible">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    

    <link rel="manifest" href="/_pwa/android/manifest.json"
          crossorigin="use-credentials">
    <link rel="preconnect" href="//www.gstatic.com" crossorigin>
    <link rel="preconnect" href="//fonts.googleapis.com" crossorigin>
    <link rel="preconnect" href="//www.google-analytics.com" crossorigin><link rel="stylesheet" href="//fonts.googleapis.com/css?family=Google+Sans:400,500,600,700|Google+Sans+Text:400,400italic,500,500italic,600,600italic,700,700italic|Roboto+Mono:400,500,700&display=swap">
      <link rel="stylesheet"
            href="//fonts.googleapis.com/css2?family=Material+Icons&family=Material+Symbols+Outlined&display=block"><link rel="stylesheet" href="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/css/app.css">
      
        <link rel="stylesheet" href="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/css/dark-theme.css" disabled>
      <link rel="shortcut icon" href="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/favicon.svg">
    <link rel="apple-touch-icon" href="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/touchicon-180.png"><link rel="canonical" href="https://developer.android.com/training/wearables/versions/7-1"><link rel="search" type="application/opensearchdescription+xml"
            title="Android Developers" href="https://developer.android.com/s/opensearch.xml">
      <link rel="alternate" hreflang="en"
          href="https://developer.android.com/training/wearables/versions/7-1" /><link rel="alternate" hreflang="x-default" href="https://developer.android.com/training/wearables/versions/7-1" /><link rel="alternate" hreflang="ar"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=ar" /><link rel="alternate" hreflang="bn"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=bn" /><link rel="alternate" hreflang="zh-Hans"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=zh-cn" /><link rel="alternate" hreflang="zh-Hant"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=zh-tw" /><link rel="alternate" hreflang="fa"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=fa" /><link rel="alternate" hreflang="fr"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=fr" /><link rel="alternate" hreflang="de"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=de" /><link rel="alternate" hreflang="he"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=he" /><link rel="alternate" hreflang="hi"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=hi" /><link rel="alternate" hreflang="id"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=id" /><link rel="alternate" hreflang="it"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=it" /><link rel="alternate" hreflang="ja"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=ja" /><link rel="alternate" hreflang="ko"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=ko" /><link rel="alternate" hreflang="pl"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=pl" /><link rel="alternate" hreflang="pt-BR"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=pt-br" /><link rel="alternate" hreflang="ru"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=ru" /><link rel="alternate" hreflang="es-419"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=es-419" /><link rel="alternate" hreflang="th"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=th" /><link rel="alternate" hreflang="tr"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=tr" /><link rel="alternate" hreflang="vi"
          href="https://developer.android.com/training/wearables/versions/7-1?hl=vi" /><link rel="alternate" type="text/markdown" href="https://developer.android.com/training/wearables/versions/7-1.md.txt"><title>Wear OS 7.1 &nbsp;|&nbsp; Android Developers</title>

<meta property="og:title" content="Wear OS 7.1 &nbsp;|&nbsp; Android Developers"><meta name="description" content="Explore Wear OS 7.1, including third-party media controls for bridged phone sessions, notification ranking sync, tethered call audio focus, and one-handed gesture testing on the emulator.">
  <meta property="og:description" content="Explore Wear OS 7.1, including third-party media controls for bridged phone sessions, notification ranking sync, tethered call audio focus, and one-handed gesture testing on the emulator."><meta property="og:url" content="https://developer.android.com/training/wearables/versions/7-1"><meta property="og:image" content="https://developer.android.com/static/images/social/android-developers.png">
  <meta property="og:image:width" content="1200">
  <meta property="og:image:height" content="675"><meta property="og:locale" content="en"><meta name="twitter:card" content="summary_large_image"><script type="application/ld+json">
  {
    "@context": "https://schema.org",
    "@type": "Article",
    
    "headline": "Wear OS 7.1"
  }
</script>
  

  

  

  

  
<meta name="keywords" content="Wear OS 7.1, Android 17, Android 17 QPR2, API level 37.2, media controls, notifications, one-handed gestures, telecom, emulator, release notes, wearables">

    </head>
  <body class="color-scheme--light"
        template="page"
        theme="android-theme"
        type="article"
        
        appearance
        
        layout="docs"
        
        
        
        
        
        display-toc
        pending>
  
    <devsite-progress type="indeterminate" id="app-progress"></devsite-progress>
  
  
    <a href="#main-content" class="skip-link button">
      
      Skip to main content
    </a>
    <section class="devsite-wrapper">
      <devsite-cookie-notification-bar></devsite-cookie-notification-bar>
        <devsite-header role="banner">
  
    





















<div class="devsite-header--inner" data-nosnippet>
  <div class="devsite-top-logo-row-wrapper-wrapper">
    <div class="devsite-top-logo-row-wrapper">
      <div class="devsite-top-logo-row">
        <button type="button" id="devsite-hamburger-menu"
          class="devsite-header-icon-button button-flat material-icons gc-analytics-event"
          data-category="Site-Wide Custom Events"
          data-label="Navigation menu button"
          visually-hidden
          aria-label="Open menu">
        </button>
        
<div class="devsite-product-name-wrapper">

  <a href="/" class="devsite-site-logo-link gc-analytics-event"
   data-category="Site-Wide Custom Events" data-label="Site logo" track-type="globalNav"
   track-name="androidDevelopers" track-metadata-position="nav"
   track-metadata-eventDetail="nav">
  
  <picture>
    
    <source srcset="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/lockup-dark-theme.png"
            media="(prefers-color-scheme: dark)"
            class="devsite-dark-theme">
    
    <img src="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/lockup.png" class="devsite-site-logo" alt="Android Developers">
  </picture>
  
</a>



</div>
        <div class="devsite-top-logo-row-middle">
          <div class="devsite-header-upper-tabs">
            
              
              
  <devsite-tabs class="upper-tabs">

    <nav class="devsite-tabs-wrapper" aria-label="Upper tabs">
      
        
          <tab class="devsite-dropdown
    devsite-dropdown-full
    
    
    ">
  
    <a href="https://developer.android.com/get-started"
    class="devsite-tabs-content gc-analytics-event android-dropdown-tab"
      track-metadata-eventdetail="https://developer.android.com/get-started"
    
       track-type="nav"
       track-metadata-position="nav - essentials"
       track-metadata-module="primary nav"
       
       
         
           data-category="Site-Wide Custom Events"
         
           data-label="Tab: Essentials"
         
           track-name="essentials"
         
       >
    Essentials
  
    </a>
    
      <button
         aria-haspopup="menu"
         aria-expanded="false"
         aria-label="Dropdown menu for Essentials"
         track-type="nav"
         track-metadata-eventdetail="https://developer.android.com/get-started"
         track-metadata-position="nav - essentials"
         track-metadata-module="primary nav"
         
          
            data-category="Site-Wide Custom Events"
          
            data-label="Tab: Essentials"
          
            track-name="essentials"
          
        
         class="devsite-tabs-dropdown-toggle devsite-icon devsite-icon-arrow-drop-down"></button>
    
  
  <div class="devsite-tabs-dropdown" role="menu" aria-label="submenu" hidden>
    <div class="devsite-tabs-dropdown-content">
      
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-dropdown-primary android-dropdown-ai">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
                <li class="devsite-nav-title" role="heading" tooltip>Build AI experiences</li>
              
              
                <li class="devsite-nav-description">Build AI-powered Android apps with Gemini APIs and more.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/ai"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/ai"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build ai experiences"
                     
                     tooltip
                  
                    
                     class="button button-primary"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Get started
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-launch">
              
                <li class="devsite-nav-title" role="heading" tooltip>Get started</li>
              
              
                <li class="devsite-nav-description">Create your first app. Use Compose for UI and adaptive app development to support multiple device form factors.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/get-started/overview"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/get-started/overview"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get started"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Hello, world!
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/adaptive-apps"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/adaptive-apps"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get started"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Adaptive apps
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/compose"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/compose"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get started"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Compose for UI
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/studio"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/studio"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get started"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      AI-powered IDE
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://google.play/business/guides/play-commerce/"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://google.play/business/guides/play-commerce/"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get started"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Monetization with Play ↗️
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/developer-verification"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/developer-verification"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get started"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Developer Verification
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/registered-app-stores"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/registered-app-stores"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get started"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Registered App Stores
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-multiple-screens">
              
                <li class="devsite-nav-title" role="heading" tooltip>Optimize by form factor</li>
              
              
                <li class="devsite-nav-description">Build apps that optimize the user experience on phones, tablets, foldables, cars, XR, and more.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/phones-tablets-foldables"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/phones-tablets-foldables"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="optimize by form factor"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Phones, tablets, foldables
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/cars"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/cars"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="optimize by form factor"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android for Cars
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/tv"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/tv"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="optimize by form factor"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android TV
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/xr"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/xr"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="optimize by form factor"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android XR
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/googlebook"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/googlebook"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="optimize by form factor"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Googlebook
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/chrome-os"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/chrome-os"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="optimize by form factor"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      ChromeOS
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/wear"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/wear"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="optimize by form factor"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Wear OS
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-platform">
              
                <li class="devsite-nav-title" role="heading" tooltip>Build by category</li>
              
              
                <li class="devsite-nav-description">Learn to build for your use case by following Google&#39;s prescriptive and opinionated guidance.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/games"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/games"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build by category"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Games
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/media"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/media"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build by category"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Camera & media
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/social-and-messaging"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/social-and-messaging"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build by category"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Social & messaging
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/health-and-fitness"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/health-and-fitness"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build by category"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Health & fitness
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/productivity"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/productivity"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build by category"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Productivity
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/work/overview"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/work/overview"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build by category"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Enterprise apps
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-stars">
              
                <li class="devsite-nav-title" role="heading" tooltip>Get the latest</li>
              
              
                <li class="devsite-nav-description">Stay in touch with the latest releases throughout the year, join our preview programs, and give us your feedback.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/latest-updates"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/latest-updates"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get the latest"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Latest updates
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/latest-updates/experimental"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/latest-updates/experimental"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get the latest"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Experimental updates
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/studio/preview"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/studio/preview"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get the latest"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android Studio preview
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/jetpack/androidx/versions"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/jetpack/androidx/versions"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get the latest"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Jetpack & Compose libraries
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/training/wearables/versions/latest"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/training/wearables/versions/latest"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get the latest"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Wear OS releases
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design-for-safety/privacy-sandbox"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design-for-safety/privacy-sandbox"
                     track-metadata-position="nav - essentials"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="get the latest"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Privacy Sandbox ↗️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
    </div>
  </div>
</tab>
        
      
        
          <tab class="devsite-dropdown
    devsite-dropdown-full
    
    
    ">
  
    <a href="https://developer.android.com/design"
    class="devsite-tabs-content gc-analytics-event android-dropdown-tab"
      track-metadata-eventdetail="https://developer.android.com/design"
    
       track-type="nav"
       track-metadata-position="nav - design &amp; plan"
       track-metadata-module="primary nav"
       
       
         
           data-category="Site-Wide Custom Events"
         
           data-label="Tab: Design &amp; Plan"
         
           track-name="design &amp; plan"
         
       >
    Design &amp; Plan
  
    </a>
    
      <button
         aria-haspopup="menu"
         aria-expanded="false"
         aria-label="Dropdown menu for Design &amp; Plan"
         track-type="nav"
         track-metadata-eventdetail="https://developer.android.com/design"
         track-metadata-position="nav - design &amp; plan"
         track-metadata-module="primary nav"
         
          
            data-category="Site-Wide Custom Events"
          
            data-label="Tab: Design &amp; Plan"
          
            track-name="design &amp; plan"
          
        
         class="devsite-tabs-dropdown-toggle devsite-icon devsite-icon-arrow-drop-down"></button>
    
  
  <div class="devsite-tabs-dropdown" role="menu" aria-label="submenu" hidden>
    <div class="devsite-tabs-dropdown-content">
      
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-dropdown-primary android-dropdown-mad">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
                <li class="devsite-nav-title" role="heading" tooltip>Excellent Experiences</li>
              
              
                <li class="devsite-nav-description">Build the best experiences for your best users.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/quality/excellent"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/quality/excellent"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="excellent experiences"
                     
                     tooltip
                  
                    
                     class="button button-primary"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Learn more
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-layout">
              
                <li class="devsite-nav-title" role="heading" tooltip>UI Design</li>
              
              
                <li class="devsite-nav-description">Design a beautiful user interface using Android best practices.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Design for Android
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/mobile"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/mobile"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Mobile
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/desktop"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/desktop"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Desktop experiences
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/xr"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/xr"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      XR Headsets & XR Glasses
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/ai-glasses"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/ai-glasses"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      AI Glasses
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/widget"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/widget"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Widgets
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/wear"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/wear"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Wear OS
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/tv"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/tv"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android TV
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/design/ui/cars"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/design/ui/cars"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="ui design"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android for Cars
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-design">
              
                <li class="devsite-nav-title" role="heading" tooltip>Architecture</li>
              
              
                <li class="devsite-nav-description">Design robust, testable, and maintainable app logic and services.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/topic/architecture/intro"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/topic/architecture/intro"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="architecture"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Introduction
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/topic/libraries/view-binding"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/topic/libraries/view-binding"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="architecture"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Libraries
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/navigation/navigation-principles"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/navigation/navigation-principles"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="architecture"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Navigation
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/topic/modularization"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/topic/modularization"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="architecture"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Modularization
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/training/testing/fundamentals"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/training/testing/fundamentals"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="architecture"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Testing
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/kotlin/multiplatform"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/kotlin/multiplatform"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="architecture"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Kotlin Multiplatform
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-vitals">
              
                <li class="devsite-nav-title" role="heading" tooltip>Quality</li>
              
              
                <li class="devsite-nav-description">Plan for app quality and align with Play store guidelines.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/quality"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/quality"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="quality"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Overview
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/quality/core-value"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/quality/core-value"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="quality"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Core value
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/quality/user-experience"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/quality/user-experience"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="quality"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      User experience
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/topics/ui/accessibility"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/topics/ui/accessibility"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="quality"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Accessibility
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/quality/technical"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/quality/technical"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="quality"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Technical quality
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/quality/excellent"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/quality/excellent"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="quality"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Excellent Experiences
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-security-2">
              
                <li class="devsite-nav-title" role="heading" tooltip>Security</li>
              
              
                <li class="devsite-nav-description">Safeguard users against threats and ensure a secure Android experience.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/security"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/security"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="security"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Overview
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/privacy"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/privacy"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="security"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Privacy
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/privacy#app-permissions"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/privacy#app-permissions"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="security"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Permissions
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/identity"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/identity"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="security"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Identity
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/security/fraud-prevention"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/security/fraud-prevention"
                     track-metadata-position="nav - design &amp; plan"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="security"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Fraud prevention
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
    </div>
  </div>
</tab>
        
      
        
          <tab class="devsite-dropdown
    devsite-dropdown-full
    devsite-active
    
    ">
  
    <a href="https://developer.android.com/develop"
    class="devsite-tabs-content gc-analytics-event android-dropdown-tab"
      track-metadata-eventdetail="https://developer.android.com/develop"
    
       track-type="nav"
       track-metadata-position="nav - develop"
       track-metadata-module="primary nav"
       aria-label="Develop, selected" 
       
         
           data-category="Site-Wide Custom Events"
         
           data-label="Tab: Develop"
         
           track-name="develop"
         
       >
    Develop
  
    </a>
    
      <button
         aria-haspopup="menu"
         aria-expanded="false"
         aria-label="Dropdown menu for Develop"
         track-type="nav"
         track-metadata-eventdetail="https://developer.android.com/develop"
         track-metadata-position="nav - develop"
         track-metadata-module="primary nav"
         
          
            data-category="Site-Wide Custom Events"
          
            data-label="Tab: Develop"
          
            track-name="develop"
          
        
         class="devsite-tabs-dropdown-toggle devsite-icon devsite-icon-arrow-drop-down"></button>
    
  
  <div class="devsite-tabs-dropdown" role="menu" aria-label="submenu" hidden>
    <div class="devsite-tabs-dropdown-content">
      
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-dropdown-primary android-dropdown-agentic">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
                <li class="devsite-nav-title" role="heading" tooltip>Build more with agents in Android</li>
              
              
                <li class="devsite-nav-description">Turn prompts into real Android experiences using your favorite agents.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/ai-tools"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/ai-tools"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build more with agents in android"
                     
                     tooltip
                  
                    
                     class="button button-primary"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Learn more
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/cli"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/cli"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="build more with agents in android"
                     
                     tooltip
                  
                    
                     class="button button-white"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Get Android CLI
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-flag">
              
                <li class="devsite-nav-title" role="heading" tooltip>Core areas</li>
              
              
                <li class="devsite-nav-description">Get the samples and docs for the features you need.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/samples"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/samples"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="core areas"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Samples
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/multidevice"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/multidevice"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="core areas"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Multidevice support
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/develop/ui"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/develop/ui"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="core areas"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      User interfaces
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/develop/background-work"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/develop/background-work"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="core areas"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Background work
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/topics/data"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/topics/data"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="core areas"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Data and files
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/develop/connectivity"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/develop/connectivity"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="core areas"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Connectivity
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/develop#core-areas"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/develop#core-areas"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="core areas"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      All core areas ⤵️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-tools-2">
              
                <li class="devsite-nav-title" role="heading" tooltip>Tools and workflow</li>
              
              
                <li class="devsite-nav-description">Use the IDE to write and build your app, or create your own pipeline.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/studio/write"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/studio/write"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Write and debug code
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/build/gradle-build-overview"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/build/gradle-build-overview"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Build projects
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/training/testing"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/training/testing"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Test your app
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/topic/performance/overview"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/topic/performance/overview"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Performance
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/tools"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/tools"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Command-line tools
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/reference/tools/gradle-api"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/reference/tools/gradle-api"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Gradle plugin API
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/bench"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/bench"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android Bench
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/ai-tools"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/ai-tools"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools and workflow"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Build with agents
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-multiple-screens">
              
                <li class="devsite-nav-title" role="heading" tooltip>Device tech</li>
              
              
                <li class="devsite-nav-description">Write code for form factors. Connect devices and share data.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/phones-tablets-foldables"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/phones-tablets-foldables"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Phones, tablets, foldables
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/googlebook"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/googlebook"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Googlebook
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/chrome-os"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/chrome-os"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      ChromeOS
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/training/cars"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/training/cars"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android for Cars
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/training/tv"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/training/tv"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android TV
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/develop/xr"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/develop/xr"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android XR
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/training/wearables"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/training/wearables"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Wear OS
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/health-and-fitness/guides"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/health-and-fitness/guides"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android Health
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/develop/better-together"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/develop/better-together"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Better Together
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/develop#devices"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/develop#devices"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="device tech"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      All devices ⤵️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-core-library">
              
                <li class="devsite-nav-title" role="heading" tooltip>Libraries</li>
              
              
                <li class="devsite-nav-description">Browse API reference documentation with all the details.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/reference/packages"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/reference/packages"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android platform
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/jetpack/androidx/explorer"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/jetpack/androidx/explorer"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Jetpack libraries
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/jetpack/androidx/releases/compose"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/jetpack/androidx/releases/compose"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Compose libraries
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developers.google.com/android/reference/packages"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developers.google.com/android/reference/packages"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Google Play services ↗️
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://play.google.com/sdks"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://play.google.com/sdks"
                     track-metadata-position="nav - develop"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Google Play SDK index ↗️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
    </div>
  </div>
</tab>
        
      
        
          <tab class="devsite-dropdown
    devsite-dropdown-full
    
    
    ">
  
    <a href="https://developer.android.com/distribute"
    class="devsite-tabs-content gc-analytics-event android-dropdown-tab"
      track-metadata-eventdetail="https://developer.android.com/distribute"
    
       track-type="nav"
       track-metadata-position="nav - google play"
       track-metadata-module="primary nav"
       
       
         
           data-category="Site-Wide Custom Events"
         
           data-label="Tab: Google Play"
         
           track-name="google play"
         
       >
    Google Play
  
    </a>
    
      <button
         aria-haspopup="menu"
         aria-expanded="false"
         aria-label="Dropdown menu for Google Play"
         track-type="nav"
         track-metadata-eventdetail="https://developer.android.com/distribute"
         track-metadata-position="nav - google play"
         track-metadata-module="primary nav"
         
          
            data-category="Site-Wide Custom Events"
          
            data-label="Tab: Google Play"
          
            track-name="google play"
          
        
         class="devsite-tabs-dropdown-toggle devsite-icon devsite-icon-arrow-drop-down"></button>
    
  
  <div class="devsite-tabs-dropdown" role="menu" aria-label="submenu" hidden>
    <div class="devsite-tabs-dropdown-content">
      
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-dropdown-primary android-dropdown-play">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
                <li class="devsite-nav-title" role="heading" tooltip>Play Console</li>
              
              
                <li class="devsite-nav-description">Publish your app or game and grow your business on Google Play.
</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://google.play/business/"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://google.play/business/"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="play console"
                     
                     tooltip
                  
                    
                     class="button button-primary"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Learn more ↗️
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://play.google.com/console"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://play.google.com/console"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="play console"
                     
                     tooltip
                  
                    
                     class="button button-white"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Go to Play Console
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-google-play">
              
                <li class="devsite-nav-title" role="heading" tooltip>Fundamentals</li>
              
              
                <li class="devsite-nav-description">Learn how to engage users, monitize, and secure your app.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/distribute/play-billing"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/distribute/play-billing"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="fundamentals"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Monetization
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/google/play/integrity"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/google/play/integrity"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="fundamentals"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Integrity
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/google/play/vitals"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/google/play/vitals"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="fundamentals"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android vitals
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/distribute/play-policies"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/distribute/play-policies"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="fundamentals"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Policies
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://google.play/business/programs"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://google.play/business/programs"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="fundamentals"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Programs ↗️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-game-controller">
              
                <li class="devsite-nav-title" role="heading" tooltip>Games Dev Center</li>
              
              
                <li class="devsite-nav-description">Develop and deliver games. Get tools, downloads, and samples.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/games"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/games"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="games dev center"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Overview
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/playcore/asset-delivery"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/playcore/asset-delivery"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="games dev center"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Asset Delivery
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/games/pgs/overview"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/games/pgs/overview"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="games dev center"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Games Services
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/games/playgames/overview"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/games/playgames/overview"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="games dev center"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Games on PC
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/games/guidelines"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/games/guidelines"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="games dev center"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Level Up guidelines
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/distribute"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/distribute"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="games dev center"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      All Play guides ⤵️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-core-library">
              
                <li class="devsite-nav-title" role="heading" tooltip>Libraries</li>
              
              
                <li class="devsite-nav-description">Browse API reference documentation with all the details.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/playcore/feature-delivery"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/playcore/feature-delivery"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Feature Delivery
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/playcore/in-app-updates"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/playcore/in-app-updates"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play In-app Updates
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/playcore/in-app-review"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/playcore/in-app-review"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play In-app Reviews
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/google/play/installreferrer"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/google/play/installreferrer"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Install Referrer
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developers.google.com/android/reference/packages"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developers.google.com/android/reference/packages"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Google Play services ↗️
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://play.google.com/sdks"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://play.google.com/sdks"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Google Play SDK index ↗️
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/distribute"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/distribute"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="libraries"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      All Play libraries ⤵️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       android-dropdown-section-icon android-dropdown-section-icon-tools-2">
              
                <li class="devsite-nav-title" role="heading" tooltip>Tools &amp; resources</li>
              
              
                <li class="devsite-nav-description">Tools for publishing, promoting, and managing your app.</li>
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/guide/app-bundle"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/guide/app-bundle"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools &amp; resources"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Android App Bundles
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/distribute/marketing-tools"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/distribute/marketing-tools"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools &amp; resources"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Brand & marketing
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developers.google.com/android-publisher/api-ref/rest"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developers.google.com/android-publisher/api-ref/rest"
                     track-metadata-position="nav - google play"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="tools &amp; resources"
                     
                     tooltip
                  >
                    
                    <div class="devsite-nav-item-title">
                      Play Console APIs ↗️
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
    </div>
  </div>
</tab>
        
      
        
          <tab class="devsite-dropdown
    devsite-dropdown-full
    
    
    ">
  
    <a href="https://developer.android.com/blog"
    class="devsite-tabs-content gc-analytics-event android-dropdown-tab android-dropdown-tab-blog android-nav-icon-new-blog"
      track-metadata-eventdetail="https://developer.android.com/blog"
    
       track-type="nav"
       track-metadata-position="nav - blog"
       track-metadata-module="primary nav"
       
       
         
           data-category="Site-Wide Custom Events"
         
           data-label="Tab: Blog"
         
           track-name="blog"
         
       >
    Blog
  
    </a>
    
      <button
         aria-haspopup="menu"
         aria-expanded="false"
         aria-label="Dropdown menu for Blog"
         track-type="nav"
         track-metadata-eventdetail="https://developer.android.com/blog"
         track-metadata-position="nav - blog"
         track-metadata-module="primary nav"
         
          
            data-category="Site-Wide Custom Events"
          
            data-label="Tab: Blog"
          
            track-name="blog"
          
        
         class="devsite-tabs-dropdown-toggle devsite-icon devsite-icon-arrow-drop-down"></button>
    
  
  <div class="devsite-tabs-dropdown" role="menu" aria-label="submenu" hidden>
    <div class="devsite-tabs-dropdown-content">
      
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-dropdown-primary android-dropdown-blog">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
                <li class="devsite-nav-title" role="heading" tooltip>the Android Developer&#39;s Blog</li>
              
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/latest"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/latest"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="the android developer&#39;s blog"
                     
                     tooltip
                  
                    
                     class="button button-primary"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Read the latest
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/authors"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/authors"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="the android developer&#39;s blog"
                     
                     tooltip
                  
                    
                     class="button button-white"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Explore the authors →
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-blog-categories-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
                <li class="devsite-nav-title" role="heading" tooltip>Explore categories</li>
              
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/categories/product-news"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/categories/product-news"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="explore categories"
                     
                     tooltip
                  
                    
                     class="android-nav-icon-product-news"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Product News
                    </div>
                    
                    <div class="devsite-nav-item-description">
                      Stay in the loop with the latest updates, feature releases, and behind-the-scenes looks at how we’re evolving.
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/categories/community"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/categories/community"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                       track-metadata-module_headline="explore categories"
                     
                     tooltip
                  
                    
                     class="android-nav-icon-community"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Community
                    </div>
                    
                    <div class="devsite-nav-item-description">
                      Discover stories from our users, spotlight features, and the collaborative projects that bring us all together.
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-blog-categories-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/categories/how-tos"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/categories/how-tos"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                     tooltip
                  
                    
                     class="android-nav-icon-how-tos"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      How-tos
                    </div>
                    
                    <div class="devsite-nav-item-description">
                      From quick tips to deep-dive tutorials, these step-by-step guides are designed to help you work smarter and faster.
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/categories/case-studies"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/categories/case-studies"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                     tooltip
                  
                    
                     class="android-nav-icon-case-studies"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Case Studies
                    </div>
                    
                    <div class="devsite-nav-item-description">
                      Real-world results from real-world users. Explore how different teams use our tools to achieve their goals.
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
        <div class="devsite-tabs-dropdown-column
                    android-dropdown android-blog-categories-dropdown">
          
            <ul class="devsite-tabs-dropdown-section
                       ">
              
              
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/categories/events-and-programs"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/categories/events-and-programs"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                     tooltip
                  
                    
                     class="android-nav-icon-events-and-programs"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Events & Programs
                    </div>
                    
                    <div class="devsite-nav-item-description">
                      Get the details on upcoming webinars, workshops, meetups, and special initiatives designed to help you grow.
                    </div>
                    
                  </a>
                </li>
              
                <li class="devsite-nav-item">
                  <a href="https://developer.android.com/blog/categories/documentation"
                    
                     track-type="nav"
                     track-metadata-eventdetail="https://developer.android.com/blog/categories/documentation"
                     track-metadata-position="nav - blog"
                     track-metadata-module="tertiary nav"
                     
                     tooltip
                  
                    
                     class="android-nav-icon-documentation"
                    
                  >
                    
                    <div class="devsite-nav-item-title">
                      Documentation
                    </div>
                    
                    <div class="devsite-nav-item-description">
                      Access detailed manuals, API references, and technical specifications to help you build and integrate with confidence.
                    </div>
                    
                  </a>
                </li>
              
            </ul>
          
        </div>
      
    </div>
  </div>
</tab>
        
      
    </nav>

  </devsite-tabs>

            
           </div>
          
<devsite-search
    enable-signin
    enable-search
    enable-suggestions
      enable-query-completion
    
    
    project-name="Wear OS 7.1"
    tenant-name="Android Developers"
    
    
    
    
    
    >
  <form class="devsite-search-form" action="https://developer.android.com/s/results" method="GET">
    <div class="devsite-search-container">
      <button type="button"
              search-open
              class="devsite-search-button devsite-header-icon-button button-flat material-icons"
              
              aria-label="Open search"></button>
      <div class="devsite-searchbox">
        <input
          aria-activedescendant=""
          aria-autocomplete="list"
          
          aria-label="Search"
          aria-expanded="false"
          aria-haspopup="listbox"
          autocomplete="off"
          class="devsite-search-field devsite-search-query"
          name="q"
          
          placeholder="Search"
          role="combobox"
          type="text"
          value=""
          >
          <div class="devsite-search-image material-icons" aria-hidden="true">
            
          </div>
          <div class="devsite-search-shortcut-icon-container" aria-hidden="true">
            <kbd class="devsite-search-shortcut-icon">/</kbd>
          </div>
      </div>
    </div>
  </form>
  <button type="button"
          search-close
          class="devsite-search-button devsite-header-icon-button button-flat material-icons"
          
          aria-label="Close search"></button>
</devsite-search>

        </div>

        

          

          

          

          <devsite-appearance-selector></devsite-appearance-selector>

          
<devsite-language-selector>
  <ul role="presentation">
    
    
    <li role="presentation">
      <a role="menuitem" lang="en"
        >English</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="de"
        >Deutsch</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="es_419"
        >Español – América Latina</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="fr"
        >Français</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="id"
        >Indonesia</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="it"
        >Italiano</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="pl"
        >Polski</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="pt_br"
        >Português – Brasil</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="vi"
        >Tiếng Việt</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="tr"
        >Türkçe</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ru"
        >Русский</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="he"
        >עברית</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ar"
        >العربيّة</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="fa"
        >فارسی</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="hi"
        >हिंदी</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="bn"
        >বাংলা</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="th"
        >ภาษาไทย</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="zh_cn"
        >中文 – 简体</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="zh_tw"
        >中文 – 繁體</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ja"
        >日本語</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ko"
        >한국어</a>
    </li>
    
  </ul>
</devsite-language-selector>


          
            <a class="devsite-header-link devsite-top-button button gc-analytics-event "
    href="https://developer.android.com/studio"
    data-category="Site-Wide Custom Events"
    data-label="Site header link: Android Studio"
    >
  Android Studio
</a>
          

        

        
          <devsite-user 
                        
                        
                          enable-profiles
                        
                        
                        id="devsite-user">
            
              
              <span class="button devsite-top-button" aria-hidden="true" visually-hidden>Sign in</span>
            
          </devsite-user>
        
        
        
      </div>
    </div>
  </div>



  <div class="devsite-collapsible-section
    
      devsite-header-no-lower-tabs
    ">
    <div class="devsite-header-background">
      
        
          <div class="devsite-product-id-row"
           >
            <div class="devsite-product-description-row">
              
                
                <div class="devsite-product-id">
                  
                  
                  
                    <ul class="devsite-breadcrumb-list"
  >
  
  <li class="devsite-breadcrumb-item
             ">
    
    
    
      
        
  <a href="https://developer.android.com/training/wearables/versions/7-1"
      
        class="devsite-breadcrumb-link gc-analytics-event"
      
        data-category="Site-Wide Custom Events"
      
        data-label="Lower Header"
      
        data-value="1"
      
        track-type="globalNav"
      
        track-name="breadcrumb"
      
        track-metadata-position="1"
      
        track-metadata-eventdetail="Wear OS 7.1"
      
    >
    
          Wear OS 7.1
        
  </a>
  
      
    
  </li>
  
</ul>
                </div>
                
              
              
            </div>
            
          </div>
          
        
      
      
    </div>
  </div>

</div>



  

  
</devsite-header>
        <devsite-book-nav scrollbars >
          
            





















<div class="devsite-book-nav-filter"
     >
  <span class="filter-list-icon material-icons" aria-hidden="true"></span>
  <input type="text"
         placeholder="Filter"
         
         aria-label="Type to filter"
         role="searchbox">
  
  <span class="filter-clear-button hidden"
        data-title="Clear filter"
        aria-label="Clear filter"
        role="button"
        tabindex="0"></span>
</div>

<nav class="devsite-book-nav devsite-nav nocontent"
     aria-label="Side menu">
  <div class="devsite-mobile-header" data-nosnippet>
    <button type="button"
            id="devsite-close-nav"
            class="devsite-header-icon-button button-flat material-icons gc-analytics-event"
            data-category="Site-Wide Custom Events"
            data-label="Close navigation"
            aria-label="Close navigation">
    </button>
    <div class="devsite-product-name-wrapper">

  <a href="/" class="devsite-site-logo-link gc-analytics-event"
   data-category="Site-Wide Custom Events" data-label="Site logo" track-type="globalNav"
   track-name="androidDevelopers" track-metadata-position="nav"
   track-metadata-eventDetail="nav">
  
  <picture>
    
    <source srcset="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/lockup-dark-theme.png"
            media="(prefers-color-scheme: dark)"
            class="devsite-dark-theme">
    
    <img src="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/lockup.png" class="devsite-site-logo" alt="Android Developers">
  </picture>
  
</a>


</div>
  </div>

  <div class="devsite-book-nav-wrapper" data-nosnippet>
    <div class="devsite-mobile-nav-top">
      
        <ul class="devsite-nav-list">
          
            <li class="devsite-nav-item">
              
  
  <a href="/get-started"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Essentials"
      
        track-name="essentials"
      
    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Essentials"
     track-type="globalNav"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Essentials
   </span>
    
  
  </a>
  

  
    <ul class="devsite-nav-responsive-tabs devsite-nav-has-menu
               ">
      
<li class="devsite-nav-item">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Essentials"
      
        track-name="essentials"
      
    >
  
    <span class="devsite-nav-text" tooltip menu="Essentials">
      More
   </span>
    
    <span class="devsite-nav-icon material-icons" data-icon="forward"
          menu="Essentials">
    </span>
    
  
  </span>
  

</li>

    </ul>
  
              
            </li>
          
            <li class="devsite-nav-item">
              
  
  <a href="/design"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Design &amp; Plan"
      
        track-name="design &amp; plan"
      
    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Design &amp; Plan"
     track-type="globalNav"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Design &amp; Plan
   </span>
    
  
  </a>
  

  
    <ul class="devsite-nav-responsive-tabs devsite-nav-has-menu
               ">
      
<li class="devsite-nav-item">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Design &amp; Plan"
      
        track-name="design &amp; plan"
      
    >
  
    <span class="devsite-nav-text" tooltip menu="Design &amp; Plan">
      More
   </span>
    
    <span class="devsite-nav-icon material-icons" data-icon="forward"
          menu="Design &amp; Plan">
    </span>
    
  
  </span>
  

</li>

    </ul>
  
              
            </li>
          
            <li class="devsite-nav-item">
              
  
  <a href="/develop"
    
       class="devsite-nav-title gc-analytics-event
              devsite-nav-has-children
              devsite-nav-active"
    

    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Develop"
      
        track-name="develop"
      
    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Develop"
     track-type="globalNav"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Develop
   </span>
    
    <span class="devsite-nav-icon material-icons" data-icon="forward"
          >
    </span>
    
  
  </a>
  

  
    <ul class="devsite-nav-responsive-tabs devsite-nav-has-menu
               ">
      
<li class="devsite-nav-item">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Develop"
      
        track-name="develop"
      
    >
  
    <span class="devsite-nav-text" tooltip menu="Develop">
      More
   </span>
    
    <span class="devsite-nav-icon material-icons" data-icon="forward"
          menu="Develop">
    </span>
    
  
  </span>
  

</li>

    </ul>
  
              
            </li>
          
            <li class="devsite-nav-item">
              
  
  <a href="/distribute"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Google Play"
      
        track-name="google play"
      
    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Google Play"
     track-type="globalNav"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Google Play
   </span>
    
  
  </a>
  

  
    <ul class="devsite-nav-responsive-tabs devsite-nav-has-menu
               ">
      
<li class="devsite-nav-item">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Google Play"
      
        track-name="google play"
      
    >
  
    <span class="devsite-nav-text" tooltip menu="Google Play">
      More
   </span>
    
    <span class="devsite-nav-icon material-icons" data-icon="forward"
          menu="Google Play">
    </span>
    
  
  </span>
  

</li>

    </ul>
  
              
            </li>
          
            <li class="devsite-nav-item">
              
  
  <a href="/blog"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Blog"
      
        track-name="blog"
      
    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Blog"
     track-type="globalNav"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Blog
   </span>
    
  
  </a>
  

  
    <ul class="devsite-nav-responsive-tabs devsite-nav-has-menu
               ">
      
<li class="devsite-nav-item">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    
      
        data-category="Site-Wide Custom Events"
      
        data-label="Tab: Blog"
      
        track-name="blog"
      
    >
  
    <span class="devsite-nav-text" tooltip menu="Blog">
      More
   </span>
    
    <span class="devsite-nav-icon material-icons" data-icon="forward"
          menu="Blog">
    </span>
    
  
  </span>
  

</li>

    </ul>
  
              
            </li>
          
          
    
    
<li class="devsite-nav-item">

  
  <a href="/studio"
    
       class="devsite-nav-title gc-analytics-event "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android Studio"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android Studio
   </span>
    
  
  </a>
  

</li>

  
          
        </ul>
      
    </div>
    
      <div class="devsite-mobile-nav-bottom">
        
          
          <ul class="devsite-nav-list" menu="_book">
            <li class="devsite-nav-item"><a href="/develop/devices"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>All devices ⍈</span></a></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Get started</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/get-started/creating"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Create and run your first Wear OS app</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>About Wear OS apps</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/apps"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/principles"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Principles of Wear OS development</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wear-v-mobile"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Wear OS versus mobile development</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Test and debug</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/get-started/emulator"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Test on the Wear OS emulator</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/get-started/debugging"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Debug a Wear OS app</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/get-started/debug-wifi"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Debug Wear OS over Wi-Fi</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/get-started/connect-phone"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Connect a watch to a phone</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/get-started/screenshots"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Capture Wear UI screenshots</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Design user interfaces</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/user-interfaces"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/design/ui/wear"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Design for Wear OS ⍈</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/accessibility"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Accessibility</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Build user interfaces</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Jetpack Compose on Wear OS</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/compose"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/design/ui/wear/guides/components/buttons"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Learn about design guidelines ⍈</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/screen-size"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Handle different screen sizes</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/previews"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Preview your UI</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/lists"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Create lists</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/pagination"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Add paging</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/migrate-to-material3"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Migrate to Material 3 Expressive</span></a></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Navigation</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/compose/navigation3"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Navigation 3</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/migrate-to-navigation3"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Migrate to Navigation 3</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/navigation"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Legacy navigation</span></a></li></ul></div></li><li class="devsite-nav-item"><a href="/training/wearables/compose/performance"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Performance</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/rotary-input"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Rotary input</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/compose/one-handed-gestures"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>One-handed gestures</span></a></li></ul></div></li><li class="devsite-nav-item"><a href="/training/wearables/views"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Maintain legacy UI with Views ⍈</span></a></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>User input</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/user-input/physical-buttons"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Physical buttons</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/user-input/wear-ime"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Create input method editors</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/user-input/voice"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Voice</span></a></li></ul></div></li><li class="devsite-nav-item"><a href="/training/wearables/apps/splash-screen"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Add a splash screen</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/status-bar"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Use the system status bar</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/always-on"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Always-on apps and system ambient mode</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Build apps</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/apps/standalone-apps"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Standalone apps</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/kids/develop"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Develop for kids</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/apps/power"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Conserve power</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/apps/auth-wear"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Authentication</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/apps/launcher"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Appear in recents and app resume</span></a></li><li class="devsite-nav-item"><a href="/docs/quality-guidelines/wear-app-quality"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Wear OS app quality ⍈</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/packaging"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Package Wear OS apps</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/creating-app-china"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Create Wear OS apps for China</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Play audio</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/apps/audio"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/apps/test-bluetooth-audio"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Test Bluetooth audio on emulators</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Manage data</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Prepare to handle data</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/data/overview"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/client-types"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Choose a client type</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/apps/permissions"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Request permissions</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/apps/location-detection"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Detect location</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/discover-devices"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Discover devices on a network</span></a></li></ul></div></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Process data</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/health-and-fitness/guides/health-services"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Read sensor data using Health Services ⍈</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/events"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Handle data layer events</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/dynamic"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Dynamic expressions</span></a></li></ul></div></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Transfer data</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/data/sync"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Sync persistent data</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/data-items"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Sync data items with the Data Layer API</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/network-communication"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Communicate directly over a network</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/transfer-to-new-mobile"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Transfer data to a new mobile device</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/data/cloud-backup-restore"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Use cloud backup and restore</span></a></li></ul></div></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Manage notifications</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/notifications"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Notifications on Wear OS</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/notifications/bridger"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Bridge across form factors</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/notifications/live-updates"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Live Updates</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/notifications/ongoing-activity"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Ongoing activities</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Create tiles</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/tiles"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>About tiles</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/get_started"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Get started with tiles</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/lifecycle"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Lifecycle of a tile</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/screen-size"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Develop for different screen sizes</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/debug"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Run and debug a tile</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/update"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Show periodic updates</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/dynamic"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Show dynamic updates</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/animations"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Animate tile elements</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/interactions"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Interact with tiles</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/tiles/versioning"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Versioning</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion
           devsite-nav-new"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Try out widgets</span><span class="devsite-nav-icon material-icons"
        data-icon="new"
        data-title="New!"
        aria-hidden="true"></span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/widgets"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>About widgets</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/widgets/get_started"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Get started with widgets</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/widgets/migration"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Migrate from tiles to widgets</span></a></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Create watch faces</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/watch-faces"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>About watch faces</span></a></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Design with Watch Face Designer</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/watch-face-designer"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/watch-face-designer/basics"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Basics</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/watch-face-designer/advanced"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Advanced usage</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/watch-face-designer/export"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Export your watch face</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/watch-face-designer/publish"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Publish to Google Play</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/watch-face-designer/licenses"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Open source licenses</span></a></li></ul></div></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Develop with Watch Face Format</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/wff"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/setup"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Setup</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/time"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Represent the time</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/weather"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Weather data</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/memory-usage"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Optimize memory usage</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/ambient"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Save power using ambient mode</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/images"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Work with images</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/text"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Work with text</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/expressions"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Build expressions</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/transform"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Dynamically change appearance</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/transform/images"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Create animated images</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/transform/content"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Dynamically change content</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/complications"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Show data in complications</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/groups"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Arrange elements into groups</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/effects"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Apply masks, blend effects, and tints</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/personalization"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Personalization overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/personalization/user-configurations"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Define user configurations</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/personalization/photos"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Support photos</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/debug"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Debug a watch face</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/build"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Build and deploy a watch face</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/wff/release-notes"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Release notes</span></a></li><li class="devsite-nav-item"><a href="/reference/wear-os/wff/watch-face"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>XML reference ⍈</span></a></li></ul></div></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Complications</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/complications"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>About complications</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/complications/exposing-data"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Expose data to complications</span></a></li></ul></div></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Publish watch faces using Watch Face Push</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/watch-face-push"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/watch-face-push/wear-os-app"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Configure Wear OS app</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/watch-face-push/phone-app"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Configure phone app</span></a></li></ul></div></li></ul></div></li>

  <li class="devsite-nav-item
           devsite-nav-expandable
           devsite-nav-accordion"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Release notes</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Platform releases</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item
           devsite-nav-new"><a href="/training/wearables/versions/7-1"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Wear OS 7.1</span><span class="devsite-nav-icon material-icons"
        data-icon="new"
        data-title="New!"
        aria-hidden="true"></span></a></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Wear OS 7</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/versions/7"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/7/setup"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Set up your app</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/7/changes"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Prepare for behavior changes</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/7/features"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Explore features</span></a></li></ul></div></li><li class="devsite-nav-item"><a href="/training/wearables/versions/6-1"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Wear OS 6.1</span></a></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Wear OS 6</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/versions/6"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/6/setup"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Set up your app</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/6/changes"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Prepare for behavior changes</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/6/features"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Explore features</span></a></li></ul></div></li><li class="devsite-nav-item"><a href="/wear/releases"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>SDK and support library</span></a></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Other releases</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/versions/5-1"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Wear OS 5.1</span></a></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Wear OS 5</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/versions/5"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/5/changes"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Prepare for behavior changes</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/5/update-target-sdk"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Update target SDK version</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/5/features"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Explore features</span></a></li></ul></div></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Wear OS 4</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item"><a href="/training/wearables/versions/4"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Overview</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/4/changes"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Prepare for behavior changes</span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/4/features"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>Explore features</span></a></li></ul></div></li></ul></div></li></ul></div></li><li class="devsite-nav-item
           devsite-nav-expandable"><div class="devsite-expandable-nav">
      <a class="devsite-nav-toggle" aria-hidden="true"></a><div class="devsite-nav-title devsite-nav-title-no-path" tabindex="0" role="button">
        <span class="devsite-nav-text" tooltip>Emulator releases</span>
      </div><ul class="devsite-nav-section"><li class="devsite-nav-item
           devsite-nav-new"><a href="/training/wearables/versions/emulator/2026/12"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>December 2026</span><span class="devsite-nav-icon material-icons"
        data-icon="new"
        data-title="New!"
        aria-hidden="true"></span></a></li><li class="devsite-nav-item"><a href="/training/wearables/versions/emulator/2026/10"
        class="devsite-nav-title"
      ><span class="devsite-nav-text" tooltip>October 2026</span></a></li></ul></div></li></ul></div></li>
          </ul>
        
        
          
    
      
      <ul class="devsite-nav-list" menu="Essentials"
          aria-label="Side menu" hidden>
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Build AI experiences
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/ai"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Get started"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Get started
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Get started
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/get-started/overview"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Hello, world!"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Hello, world!
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/adaptive-apps"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Adaptive apps"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Adaptive apps
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/compose"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Compose for UI"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Compose for UI
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/studio"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: AI-powered IDE"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      AI-powered IDE
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://google.play/business/guides/play-commerce/"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Monetization with Play ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Monetization with Play ↗️
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/developer-verification"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Developer Verification"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Developer Verification
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/registered-app-stores"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Registered App Stores"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Registered App Stores
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Optimize by form factor
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/phones-tablets-foldables"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Phones, tablets, foldables"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Phones, tablets, foldables
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/cars"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android for Cars"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android for Cars
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/tv"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android TV"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android TV
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/xr"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android XR"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android XR
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/googlebook"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Googlebook"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Googlebook
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/chrome-os"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: ChromeOS"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      ChromeOS
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/wear"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Wear OS"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Wear OS
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Build by category
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/games"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Games"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Games
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/media"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Camera &amp; media"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Camera &amp; media
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/social-and-messaging"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Social &amp; messaging"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Social &amp; messaging
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/health-and-fitness"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Health &amp; fitness"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Health &amp; fitness
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/productivity"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Productivity"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Productivity
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/work/overview"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Enterprise apps"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Enterprise apps
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Get the latest
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/latest-updates"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Latest updates"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Latest updates
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/latest-updates/experimental"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Experimental updates"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Experimental updates
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/studio/preview"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android Studio preview"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android Studio preview
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/jetpack/androidx/versions"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Jetpack &amp; Compose libraries"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Jetpack &amp; Compose libraries
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/training/wearables/versions/latest"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Wear OS releases"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Wear OS releases
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design-for-safety/privacy-sandbox"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Privacy Sandbox ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Privacy Sandbox ↗️
   </span>
    
  
  </a>
  

</li>

            
          
        
      </ul>
    
  
    
      
      <ul class="devsite-nav-list" menu="Design &amp; Plan"
          aria-label="Side menu" hidden>
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Excellent Experiences
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/quality/excellent"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Learn more"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Learn more
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      UI Design
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Design for Android"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Design for Android
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/mobile"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Mobile"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Mobile
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/desktop"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Desktop experiences"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Desktop experiences
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/xr"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: XR Headsets &amp; XR Glasses"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      XR Headsets &amp; XR Glasses
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/ai-glasses"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: AI Glasses"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      AI Glasses
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/widget"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Widgets"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Widgets
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/wear"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Wear OS"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Wear OS
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/tv"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android TV"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android TV
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/design/ui/cars"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android for Cars"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android for Cars
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Architecture
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/topic/architecture/intro"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Introduction"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Introduction
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/topic/libraries/view-binding"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Libraries"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Libraries
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/guide/navigation/navigation-principles"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Navigation"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Navigation
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/topic/modularization"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Modularization"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Modularization
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/training/testing/fundamentals"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Testing"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Testing
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/kotlin/multiplatform"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Kotlin Multiplatform"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Kotlin Multiplatform
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Quality
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/quality"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Overview"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Overview
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/quality/core-value"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Core value"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Core value
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/quality/user-experience"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: User experience"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      User experience
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/guide/topics/ui/accessibility"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Accessibility"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Accessibility
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/quality/technical"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Technical quality"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Technical quality
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/quality/excellent"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Excellent Experiences"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Excellent Experiences
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Security
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/security"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Overview"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Overview
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/privacy"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Privacy"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Privacy
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/privacy#app-permissions"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Permissions"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Permissions
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/identity"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Identity"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Identity
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/security/fraud-prevention"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Fraud prevention"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Fraud prevention
   </span>
    
  
  </a>
  

</li>

            
          
        
      </ul>
    
  
    
      
      <ul class="devsite-nav-list" menu="Develop"
          aria-label="Side menu" hidden>
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Build more with agents in Android
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/ai-tools"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Learn more"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Learn more
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/cli"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Get Android CLI"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Get Android CLI
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Core areas
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/samples"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Samples"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Samples
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/multidevice"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Multidevice support"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Multidevice support
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/develop/ui"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: User interfaces"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      User interfaces
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/develop/background-work"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Background work"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Background work
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/guide/topics/data"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Data and files"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Data and files
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/develop/connectivity"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Connectivity"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Connectivity
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/develop#core-areas"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: All core areas ⤵️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      All core areas ⤵️
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Tools and workflow
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/studio/write"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Write and debug code"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Write and debug code
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/build/gradle-build-overview"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Build projects"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Build projects
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/training/testing"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Test your app"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Test your app
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/topic/performance/overview"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Performance"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Performance
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/tools"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Command-line tools"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Command-line tools
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/reference/tools/gradle-api"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Gradle plugin API"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Gradle plugin API
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/bench"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android Bench"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android Bench
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/ai-tools"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Build with agents"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Build with agents
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Device tech
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/phones-tablets-foldables"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Phones, tablets, foldables"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Phones, tablets, foldables
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/googlebook"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Googlebook"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Googlebook
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/chrome-os"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: ChromeOS"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      ChromeOS
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/training/cars"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android for Cars"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android for Cars
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/training/tv"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android TV"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android TV
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/develop/xr"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android XR"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android XR
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/training/wearables"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Wear OS"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Wear OS
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/health-and-fitness/guides"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android Health"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android Health
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/develop/better-together"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Better Together"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Better Together
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/develop#devices"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: All devices ⤵️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      All devices ⤵️
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Libraries
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/reference/packages"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android platform"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android platform
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/jetpack/androidx/explorer"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Jetpack libraries"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Jetpack libraries
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/jetpack/androidx/releases/compose"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Compose libraries"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Compose libraries
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://developers.google.com/android/reference/packages"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Google Play services ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Google Play services ↗️
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://play.google.com/sdks"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Google Play SDK index ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Google Play SDK index ↗️
   </span>
    
  
  </a>
  

</li>

            
          
        
      </ul>
    
  
    
      
      <ul class="devsite-nav-list" menu="Google Play"
          aria-label="Side menu" hidden>
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Play Console
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="https://google.play/business/"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Learn more ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Learn more ↗️
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://play.google.com/console"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Go to Play Console"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Go to Play Console
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Fundamentals
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/distribute/play-billing"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Monetization"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Monetization
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/google/play/integrity"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Integrity"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Integrity
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/google/play/vitals"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android vitals"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android vitals
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/distribute/play-policies"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Policies"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Policies
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://google.play/business/programs"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Programs ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Programs ↗️
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Games Dev Center
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/games"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Overview"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Overview
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/guide/playcore/asset-delivery"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Asset Delivery"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Asset Delivery
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/games/pgs/overview"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Games Services"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Games Services
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/games/playgames/overview"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Games on PC"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Games on PC
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/games/guidelines"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Level Up guidelines"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Level Up guidelines
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/distribute"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: All Play guides ⤵️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      All Play guides ⤵️
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Libraries
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/guide/playcore/feature-delivery"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Feature Delivery"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Feature Delivery
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/guide/playcore/in-app-updates"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play In-app Updates"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play In-app Updates
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/guide/playcore/in-app-review"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play In-app Reviews"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play In-app Reviews
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/google/play/installreferrer"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Install Referrer"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Install Referrer
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://developers.google.com/android/reference/packages"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Google Play services ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Google Play services ↗️
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://play.google.com/sdks"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Google Play SDK index ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Google Play SDK index ↗️
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/distribute"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: All Play libraries ⤵️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      All Play libraries ⤵️
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Tools &amp; resources
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/guide/app-bundle"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Android App Bundles"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Android App Bundles
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/distribute/marketing-tools"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Brand &amp; marketing"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Brand &amp; marketing
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="https://developers.google.com/android-publisher/api-ref/rest"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Play Console APIs ↗️"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Play Console APIs ↗️
   </span>
    
  
  </a>
  

</li>

            
          
        
      </ul>
    
  
    
      
      <ul class="devsite-nav-list" menu="Blog"
          aria-label="Side menu" hidden>
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      the Android Developer&#39;s Blog
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/blog/latest"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Read the latest"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Read the latest
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/blog/authors"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Explore the authors →"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Explore the authors →
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
              
<li class="devsite-nav-item devsite-nav-heading">

  
  <span
    
       class="devsite-nav-title"
       tooltip
    
    >
  
    <span class="devsite-nav-text" tooltip >
      Explore categories
   </span>
    
  
  </span>
  

</li>

            
            
              
<li class="devsite-nav-item">

  
  <a href="/blog/categories/product-news"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Product News"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Product News
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/blog/categories/community"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Community"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Community
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
            
              
<li class="devsite-nav-item">

  
  <a href="/blog/categories/how-tos"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: How-tos"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      How-tos
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/blog/categories/case-studies"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Case Studies"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Case Studies
   </span>
    
  
  </a>
  

</li>

            
          
        
          
            
            
              
<li class="devsite-nav-item">

  
  <a href="/blog/categories/events-and-programs"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Events &amp; Programs"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Events &amp; Programs
   </span>
    
  
  </a>
  

</li>

            
              
<li class="devsite-nav-item">

  
  <a href="/blog/categories/documentation"
    
       class="devsite-nav-title gc-analytics-event
              
              "
    

    
     data-category="Site-Wide Custom Events"
     data-label="Responsive Tab: Documentation"
     track-type="navMenu"
     track-metadata-eventDetail="globalMenu"
     track-metadata-position="nav">
  
    <span class="devsite-nav-text" tooltip >
      Documentation
   </span>
    
  
  </a>
  

</li>

            
          
        
      </ul>
    
  
        
        
          
    
  
        
      </div>
    
  </div>
</nav>
          
        </devsite-book-nav>
      
      <section id="gc-wrapper">
        <main role="main" id="main-content" class="devsite-main-content"
            
              has-book-nav
              has-sidebar
            >
          <div class="devsite-sidebar">
            <div class="devsite-sidebar-content" data-nosnippet>
                
                <devsite-toc class="devsite-nav"
                            role="navigation"
                            aria-label="On this page"
                            depth="2"
                            scrollbars
                  ></devsite-toc>
                <devsite-recommendations-sidebar class="nocontent devsite-nav">
                </devsite-recommendations-sidebar>
            </div>
          </div>
          <devsite-content>
            
              










<article class="devsite-article">
  
  
  
  
  

  <div class="devsite-article-meta nocontent" role="navigation" data-nosnippet>
    
    
    <ul class="devsite-breadcrumb-list"
  
    aria-label="Breadcrumb">
  
  <li class="devsite-breadcrumb-item
             ">
    
    
    
      
        
  <a href="https://developer.android.com/"
      
        class="devsite-breadcrumb-link gc-analytics-event"
      
        data-category="Site-Wide Custom Events"
      
        data-label="Breadcrumbs"
      
        data-value="1"
      
        track-type="globalNav"
      
        track-name="breadcrumb"
      
        track-metadata-position="1"
      
        track-metadata-eventdetail="Android Developers"
      
    >
    
          Android Developers
        
  </a>
  
      
    
  </li>
  
  <li class="devsite-breadcrumb-item
             ">
    
      
      <div class="devsite-breadcrumb-guillemet material-icons" aria-hidden="true"></div>
    
    
    
      
        
  <a href="https://developer.android.com/develop"
      
        class="devsite-breadcrumb-link gc-analytics-event"
      
        data-category="Site-Wide Custom Events"
      
        data-label="Breadcrumbs"
      
        data-value="2"
      
        track-type="globalNav"
      
        track-name="breadcrumb"
      
        track-metadata-position="2"
      
        track-metadata-eventdetail="Develop"
      
    >
    
          Develop
        
  </a>
  
      
    
  </li>
  
  <li class="devsite-breadcrumb-item
             ">
    
      
      <div class="devsite-breadcrumb-guillemet material-icons" aria-hidden="true"></div>
    
    
    
      
        
  <a href="https://developer.android.com/develop/devices"
      
        class="devsite-breadcrumb-link gc-analytics-event"
      
        data-category="Site-Wide Custom Events"
      
        data-label="Breadcrumbs"
      
        data-value="3"
      
        track-type="globalNav"
      
        track-name="breadcrumb"
      
        track-metadata-position="3"
      
        track-metadata-eventdetail="Devices"
      
    >
    
          Devices
        
  </a>
  
      
    
  </li>
  
  <li class="devsite-breadcrumb-item
             ">
    
      
      <div class="devsite-breadcrumb-guillemet material-icons" aria-hidden="true"></div>
    
    
    
      
        
  <a href="https://developer.android.com/training/wearables/versions/7-1"
      
        class="devsite-breadcrumb-link gc-analytics-event"
      
        data-category="Site-Wide Custom Events"
      
        data-label="Breadcrumbs"
      
        data-value="4"
      
        track-type="globalNav"
      
        track-name="breadcrumb"
      
        track-metadata-position="4"
      
        track-metadata-eventdetail="Wear OS 7.1"
      
    >
    
          Wear OS 7.1
        
  </a>
  
      
    
  </li>
  
</ul>
    
      
    <devsite-thumb-rating position="header">
    </devsite-thumb-rating>
  
    
  </div>
  
    <h1 class="devsite-page-title" tabindex="-1">
      Wear OS 7.1<span data-nosnippet>
    <devsite-actions hidden><devsite-feature-tooltip
      ack-key="AckCollectionsBookmarkTooltipDismiss"
      analytics-category="Site-Wide Custom Events"
      analytics-action-show="Callout Profile displayed"
      analytics-action-close="Callout Profile dismissed"
      analytics-label="Create Collection Callout"
      class="devsite-page-bookmark-tooltip nocontent"
      dismiss-button="true"
      id="devsite-collections-dropdown"
      
      dismiss-button-text="Dismiss"

      
      close-button-text="Got it">

    
    
      <devsite-bookmark></devsite-bookmark>
    

    <span slot="popout-heading" data-nosnippet>
      
      Stay organized with collections
    </span>
    <span slot="popout-contents" data-nosnippet>
      
      Save and categorize content based on your preferences.
    </span>
  </devsite-feature-tooltip>
      <devsite-llm-tools></devsite-llm-tools></devsite-actions>
  </span>
  
      
    </h1>
  <div class="devsite-page-title-meta"><devsite-view-release-notes></devsite-view-release-notes></div>
  

  <devsite-toc class="devsite-nav"
    depth="2"
    devsite-toc-embedded
    >
  </devsite-toc>
  
    
    <div data-nosnippet>
      <devsite-recommendations-dropdown class="nocontent">
      </devsite-recommendations-dropdown>
    </div>
    
  <div class="devsite-article-body clearfix
  ">

  
    
    


<p>Explore Wear OS 7.1, available on select devices and in the official emulator
in Android Studio. Wear OS 7.1 is based on Android 17 QPR2 (API level 37.2,
<code translate="no" dir="ltr">Build.VERSION_CODES_FULL.CINNAMON_BUN_2</code>).</p>
<aside class="note"><strong>Note:</strong><span> To help you adopt new features smoothly, Wear OS 7.1 is an incremental
minor SDK release with no planned breaking behavior changes. To review all
platform API additions in API level 37.2, see the <a href="/sdk/api_diff/37.2/changes">API 37.2 diff report</a>.</span></aside>
<h2 id="configure-build" data-text="Configure your build for API level 37.2" tabindex="-1">Configure your build for API level 37.2</h2>

<p>You don&#39;t need to raise <code translate="no" dir="ltr">minSdk</code> or <code translate="no" dir="ltr">targetSdk</code> to run on Wear OS 7.1. If your
app uses new APIs introduced in API level 37.2, such as
<code translate="no" dir="ltr">Connection.PROPERTY_IS_TETHERED_CALL</code> or <a href="/topic/performance/memory/app-memory-budgets">app memory budgets</a>, configure
<code translate="no" dir="ltr">compileSdk</code> with <code translate="no" dir="ltr">minorApiLevel = 2</code> in your module&#39;s <code translate="no" dir="ltr">build.gradle.kts</code> or
<code translate="no" dir="ltr">build.gradle</code> file and guard runtime calls with
<code translate="no" dir="ltr">Build.VERSION.SDK_INT_FULL &gt;= Build.VERSION_CODES_FULL.CINNAMON_BUN_2</code>:</p>
<div><devsite-selector data-ds-scope="code-sample">
<section><h3 id="kotlin" data-text="Kotlin" tabindex="-1">Kotlin</h3><div></div><devsite-code><pre class="devsite-click-to-copy" translate="no" dir="ltr" is-upgraded syntax="Kotlin"><code translate="no" dir="ltr"><span class="devsite-syntax-n">android</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-p">{</span>
<span class="devsite-syntax-w">    </span><span class="devsite-syntax-n">compileSdk</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-p">{</span>
<span class="devsite-syntax-w">        </span><span class="devsite-syntax-n">version</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-o">=</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-n">release</span><span class="devsite-syntax-p">(</span><span class="devsite-syntax-m">37</span><span class="devsite-syntax-p">)</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-p">{</span>
<span class="devsite-syntax-w">            </span><span class="devsite-syntax-n">minorApiLevel</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-o">=</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-m">2</span>
<span class="devsite-syntax-w">        </span><span class="devsite-syntax-p">}</span>
<span class="devsite-syntax-w">    </span><span class="devsite-syntax-p">}</span>
<span class="devsite-syntax-p">}</span>
</code></pre></devsite-code></section>
<section><h3 id="groovy" data-text="Groovy" tabindex="-1">Groovy</h3><div></div><devsite-code><pre class="devsite-click-to-copy" translate="no" dir="ltr" is-upgraded syntax="Groovy"><code translate="no" dir="ltr"><span class="devsite-syntax-n">android</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-o">{</span>
<span class="devsite-syntax-w">    </span><span class="devsite-syntax-n">compileSdk</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-o">{</span>
<span class="devsite-syntax-w">        </span><span class="devsite-syntax-n">version</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-o">=</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-n">release</span><span class="devsite-syntax-o">(</span><span class="devsite-syntax-mi">37</span><span class="devsite-syntax-o">)</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-o">{</span>
<span class="devsite-syntax-w">            </span><span class="devsite-syntax-n">it</span><span class="devsite-syntax-o">.</span><span class="devsite-syntax-na">minorApiLevel</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-o">=</span><span class="devsite-syntax-w"> </span><span class="devsite-syntax-mi">2</span>
<span class="devsite-syntax-w">        </span><span class="devsite-syntax-o">}</span>
<span class="devsite-syntax-w">    </span><span class="devsite-syntax-o">}</span>
<span class="devsite-syntax-o">}</span>
</code></pre></devsite-code></section>
</devsite-selector></div>
<h2 id="features" data-text="Explore new features" tabindex="-1">Explore new features</h2>

<p>Wear OS 7.1 introduces several platform enhancements and developer capabilities
for media, notifications, calls, and gestures.</p>

<h3 id="3p-media-controls" data-text="Third-party media controls for bridged phone sessions" tabindex="-1">Third-party media controls for bridged phone sessions</h3>

<p>Previously, phone media sessions bridged to a paired watch were accessible only
to system apps. Starting in Wear OS 7.1, the system makes bridged phone media
sessions available directly to your media app, as long as it&#39;s installed on the
watch. This lets your app show its own player UI for remote phone sessions while
the system handles data bridging.</p>

<p>To support bridged phone media sessions in your app, verify that your app meets
the following requirements:</p>

<ul>
<li><strong>Match app identity across devices:</strong> Your watch app must use the same
package name and signing certificate as the phone app that created the
media session.</li>
<li><strong>Declare a remote media activity:</strong> Add an activity in your watch app&#39;s
<code translate="no" dir="ltr">AndroidManifest.xml</code> with <code translate="no" dir="ltr">android:exported</code> set to <code translate="no" dir="ltr">true</code>, the
<code translate="no" dir="ltr">com.google.wear.services.media.action.REMOTE_MEDIA_ACTIVITY</code> intent action,
and the <code translate="no" dir="ltr">android.intent.category.DEFAULT</code> category. When a matching bridged
session is active, system surfaces such as <a href="/training/wearables/notifications/ongoing-activity">ongoing activities</a> launch
this activity instead of the default system media controls.</li>
<li><p><strong>Query your app&#39;s active sessions:</strong> Retrieve active sessions for your
package—including bridged sessions—using
<a href="/reference/android/media/session/MediaSessionManager#getActiveSessionsForPackage(java.lang.String)"><code translate="no" dir="ltr">MediaSessionManager.getActiveSessionsForPackage()</code></a> and observe
changes using
<a href="/reference/android/media/session/MediaSessionManager#addOnActiveSessionsForPackageChangedListener(java.lang.String,%20java.util.concurrent.Executor,%20android.media.session.MediaSessionManager.OnActiveSessionsChangedListener)"><code translate="no" dir="ltr">MediaSessionManager.addOnActiveSessionsForPackageChangedListener()</code></a>.</p>

<p>On API level 37 and higher, querying your own package doesn&#39;t require the
<code translate="no" dir="ltr">MEDIA_CONTENT_CONTROL</code> permission. If you use <a href="/media/media3">Jetpack Media3</a>, use
<a href="/reference/androidx/media3/session/MediaSessionManager"><code translate="no" dir="ltr">androidx.media3.session.MediaSessionManager</code></a> (available in Media3
1.11.0 and higher) to query active sessions and obtain Media3
<a href="/reference/androidx/media3/session/SessionToken"><code translate="no" dir="ltr">SessionToken</code></a> instances. To distinguish between bridged phone
sessions and local watch sessions returned by these APIs, check that
<code translate="no" dir="ltr">getPlaybackInfo().getPlaybackType()</code> returns <code translate="no" dir="ltr">PLAYBACK_TYPE_REMOTE</code>. If
you&#39;re using Jetpack Media3, instead check that
<code translate="no" dir="ltr">getDeviceInfo().playbackType</code> equals <code translate="no" dir="ltr">PLAYBACK_TYPE_REMOTE</code>.</p></li>
</ul>

<p>Because watches can disconnect from paired phones, design your player UI to
handle disconnected states gracefully by falling back to local or cached
playback options. Learn more about <a href="/topic/architecture/data-layer/offline-first">cross-device and offline patterns</a>.</p>

<h3 id="notification-ranking-sync" data-text="Notification ranking sync and AI conversation summaries" tabindex="-1">Notification ranking sync and AI conversation summaries</h3>

<p>Wear OS 7.1 continuously synchronizes <code translate="no" dir="ltr">Ranking</code> metadata of notifications
between a paired phone and the watch notification tray. This includes
asynchronous AI-generated conversation summaries (when paired with a phone
running Android 16 or higher that supports notification summaries), dynamic
grouping keys, and channel updates. When the system refreshes and updates the
ranking metadata for existing notifications, the cards in place, and the
device doesn&#39;t re-trigger sound or vibration alerts.</p>

<p>If your watch app disables <a href="/training/wearables/notifications/bridger">notification bridging</a> and posts watch-local
notifications alongside your phone app, Wear OS 7.1 uses content-based
cross-device matching to attach phone-generated <code translate="no" dir="ltr">Ranking</code> metadata—such as AI
conversation summaries—to the matching watch-local notification.</p>

<p>To help the platform match your phone and watch notifications reliably, follow
these practices:</p>

<ul>
<li>Use the same package name and matching user profile on both the phone and
watch.</li>
<li>Keep notification titles consistent across devices. For
<a href="/reference/android/app/Notification.MessagingStyle"><code translate="no" dir="ltr">Notification.MessagingStyle</code></a>, align conversation titles for group
chats and sender names for direct-message chats. For other notification
styles, align <code translate="no" dir="ltr">EXTRA_TITLE_BIG</code> and <code translate="no" dir="ltr">EXTRA_TITLE</code>.</li>
<li>Keep collapsed notification content consistent across devices. For
<code translate="no" dir="ltr">MessagingStyle</code>, match the latest message text for direct-message chats or
<code translate="no" dir="ltr">&quot;&lt;sender&gt;: &lt;text&gt;&quot;</code> for group chats; for <code translate="no" dir="ltr">InboxStyle</code>, align
<code translate="no" dir="ltr">EXTRA_TEXT_LINES</code>. For other styles, align <code translate="no" dir="ltr">EXTRA_BIG_TEXT</code> and
<code translate="no" dir="ltr">EXTRA_TEXT</code>.</li>
</ul>

<h3 id="tethered-call-audio" data-text="Tethered call audio focus management" tabindex="-1">Tethered call audio focus management</h3>

<p>Android 17 QPR2 (API level 37.2) introduces
<a href="/reference/android/telecom/Connection#PROPERTY_IS_TETHERED_CALL"><code translate="no" dir="ltr">Connection.PROPERTY_IS_TETHERED_CALL</code></a> and
<a href="/reference/android/telecom/Call.Details#PROPERTY_IS_TETHERED_CALL"><code translate="no" dir="ltr">Call.Details.PROPERTY_IS_TETHERED_CALL</code></a> to identify calls that are
synchronized from a paired primary device, such as a phone call represented on a
paired watch.</p>

<p>When a tethered call carries this property, the telecom framework manages local
audio focus on the watch to pause local media playback and support audio
routing through the watch speaker as if the user had initiated the call locally
on the watch. Calling apps that use <a href="/reference/android/telecom/ConnectionService"><code translate="no" dir="ltr">ConnectionService</code></a> can apply this
property for tethered connections on API level 37.2 and higher, though it
cannot be combined with <code translate="no" dir="ltr">PROPERTY_SELF_MANAGED</code>.</p>

<p>If your watch app plays audio, it should handle <a href="/media/optimize/audio-focus">audio focus</a> loss
gracefully so that playback pauses and resumes cleanly around active
tethered calls. See <a href="/training/wearables/apps/audio">audio on Wear OS</a> for playback guidance.</p>

<h3 id="one-handed-gestures" data-text="One-handed gestures emulator support and tray gestures" tabindex="-1">One-handed gestures emulator support and tray gestures</h3>

<p>Wear OS 7.1 enables the <a href="/training/wearables/compose/one-handed-gestures">one-handed gestures</a> framework on the public
emulator, allowing you to test Compose for Wear OS gesture APIs using
<a href="/training/wearables/compose/one-handed-gestures#test-and-debug-adb">ADB simulation commands</a>. Wear OS 7.1 also expands system one-handed
gesture support within the notification tray.</p>

<h3 id="android-17-qpr2-apis" data-text="Additional platform APIs in Android 17 QPR2" tabindex="-1">Additional platform APIs in Android 17 QPR2</h3>

<p>Built on Android 17 QPR2 (API level 37.2), Wear OS 7.1 includes core Android
platform additions that help optimize apps on memory-constrained wearable
devices, including <a href="/topic/performance/memory/app-memory-budgets">app memory budgets</a>. Pair these capabilities with the
power efficiency recommendations in the guide about how to <a href="/training/wearables/apps/power">conserve power and
battery</a>.</p>

<h2 id="test-on-emulator" data-text="Test your app on the official emulator" tabindex="-1">Test your app on the official emulator</h2>

<p>To run Wear OS 7.1 in the official emulator, complete the steps shown in the
<a href="/training/wearables/versions/emulator/2026/12">Wear OS 7.1 stable emulator release notes</a>.</p>

<h2 id="release-notes" data-text="Release notes" tabindex="-1">Release notes</h2>

<p>The system image for Wear OS 7.1, available on supported devices and on the
emulator, has the following characteristics (for emulator-specific setup notes,
see the <a href="/training/wearables/versions/emulator/2026/12">Wear OS 7.1 stable emulator release notes</a>):</p>

<table class="responsive fixed">
  <colgroup>
    <col width="240px"/>
    <col/>
  </colgroup>
  <tbody>
    <tr>
      <td><b>Release date</b></td>
      <td>December 2, 2026</td>
    </tr>
    <tr>
      <td><b>Android version</b></td>
      <td>Android 17 QPR2 (API level 37.2)</td>
    </tr>
    <tr>
      <td><b>Build ID (emulator)</b></td>
      <td><code translate="no" dir="ltr">CP4A.261205.006.E1</code></td>
    </tr>
    <tr>
      <td><b>Emulator support</b></td>
      <td>Intel x86 (64-bit), ARM (v8-A)</td>
    </tr>
  </tbody>
</table>

  

  
</div>

  
    
      <devsite-recommendations display="in-page" hidden yield>
      </devsite-recommendations>
    
    
      
    <devsite-thumb-rating position="footer">
    </devsite-thumb-rating>
  
       
    
    
      <devsite-recommendations id="recommendations-link" yield></devsite-recommendations>
    
  

  <div class="devsite-floating-action-buttons"></div></article>


<devsite-content-footer class="nocontent">
  <div data-nosnippet>
    <p>Content and code samples on this page are subject to the licenses described in the <a href="/license">Content License</a>. Java and OpenJDK are trademarks or registered trademarks of Oracle and/or its affiliates.</p>
    <p>Last updated 2026-12-02 UTC.</p>
  </div>
</devsite-content-footer>


<devsite-notification
>
</devsite-notification>


  
<div class="devsite-content-data">
  
  
    <template class="devsite-content-data-template">
      [[["Easy to understand","easyToUnderstand","thumb-up"],["Solved my problem","solvedMyProblem","thumb-up"],["Other","otherUp","thumb-up"]],[["Missing the information I need","missingTheInformationINeed","thumb-down"],["Too complicated / too many steps","tooComplicatedTooManySteps","thumb-down"],["Out of date","outOfDate","thumb-down"],["Samples / code issue","samplesCodeIssue","thumb-down"],["Other","otherDown","thumb-down"]],["Last updated 2026-12-02 UTC."],[],[]]
    </template>
  
</div>
            
          </devsite-content>
        </main>
        <devsite-footer-promos class="devsite-footer">
          
            

<nav class="devsite-footer-promos nocontent"
     aria-label="Promotions">
  <div data-nosnippet>
    <ul class="devsite-footer-promos-list">
    
    <li class="devsite-footer-promo">
      <a href="//x.com/AndroidDev"
         class="devsite-footer-promo-title gc-analytics-event"
         data-category="Site-Wide Custom Events"
       
       
         data-label="Footer X Promo"
       >
        
        
        <picture>
          
          <source class="devsite-dark-theme"
                  srcset="https://developer.android.com/_static/android/images/logo-x_dt.svg"
                  media="(prefers-color-scheme: dark)">
          
          <img class="devsite-footer-promo-icon"
                src="/_static/android/images/logo-x.svg"
                loading="lazy"
                alt="X">
        </picture>
        
        <span class="devsite-footer-promo-label">
          X
        </span>
      </a>
      <div class="devsite-footer-promo-description">Follow @AndroidDev on X</div>
    </li>
    
    <li class="devsite-footer-promo">
      <a href="//www.youtube.com/user/androiddevelopers"
         class="devsite-footer-promo-title gc-analytics-event"
         data-category="Site-Wide Custom Events"
       
       
         data-label="Footer YouTube Promo"
       >
        
        
        <picture>
          
          <source class="devsite-dark-theme"
                  srcset="https://developer.android.com/_static/android/images/logo-youtube_dt.svg"
                  media="(prefers-color-scheme: dark)">
          
          <img class="devsite-footer-promo-icon"
                src="//www.gstatic.com/images/icons/material/product/2x/youtube_48dp.png"
                loading="lazy"
                alt="YouTube">
        </picture>
        
        <span class="devsite-footer-promo-label">
          YouTube
        </span>
      </a>
      <div class="devsite-footer-promo-description">Check out Android Developers on YouTube</div>
    </li>
    
    <li class="devsite-footer-promo">
      <a href="//www.linkedin.com/showcase/androiddev"
         class="devsite-footer-promo-title gc-analytics-event"
         data-category="Site-Wide Custom Events"
       
       
         data-label="Footer LinkedIn Promo"
       >
        
        
        <picture>
          
          <source class="devsite-dark-theme"
                  srcset="https://developer.android.com/_static/android/images/logo-linkedin_dt.svg"
                  media="(prefers-color-scheme: dark)">
          
          <img class="devsite-footer-promo-icon"
                src="/_static/android/images/logo-linkedin.svg"
                loading="lazy"
                alt="LinkedIn">
        </picture>
        
        <span class="devsite-footer-promo-label">
          LinkedIn
        </span>
      </a>
      <div class="devsite-footer-promo-description">Connect with the Android Developers community on LinkedIn</div>
    </li>
    
    </ul>
  </div>
</nav>

          
        </devsite-footer-promos>
        <devsite-footer-linkboxes class="devsite-footer">
          
            
<nav class="devsite-footer-linkboxes nocontent"
     aria-label="Footer links">
  
  <div data-nosnippet>
    <ul class="devsite-footer-linkboxes-list">
    
    <li class="devsite-footer-linkbox ">
    <h3 class="devsite-footer-linkbox-heading no-link">More Android</h3>
      <ul class="devsite-footer-linkbox-list">
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//www.android.com"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 1)"
            >
            
          
            Android
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//www.android.com/enterprise/"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 2)"
            >
            
          
            Android for Enterprise
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//www.android.com/security-center/"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 3)"
            >
            
          
            Security
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//source.android.com"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 4)"
            >
            
          
            Source
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/news"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 5)"
            >
            
          
            News
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//android-developers.googleblog.com/"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 6)"
            >
            
          
            Blog
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/podcasts"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 7)"
            >
            
              
              
            
          
            Podcasts
          
          </a>
          
          
        </li>
        
      </ul>
    </li>
    
    <li class="devsite-footer-linkbox ">
    <h3 class="devsite-footer-linkbox-heading no-link">Discover</h3>
      <ul class="devsite-footer-linkbox-list">
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/games"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 1)"
            >
            
          
            Gaming
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/ml"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 2)"
            >
            
          
            Machine Learning
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/health-and-fitness"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 3)"
            >
            
          
            Health & Fitness
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/media"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 4)"
            >
            
          
            Camera & Media
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/privacy"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 5)"
            >
            
          
            Privacy
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/training/connectivity/5g"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 6)"
            >
            
              
              
            
          
            5G
          
          </a>
          
          
        </li>
        
      </ul>
    </li>
    
    <li class="devsite-footer-linkbox ">
    <h3 class="devsite-footer-linkbox-heading no-link">Android Devices</h3>
      <ul class="devsite-footer-linkbox-list">
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/large-screens"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 1)"
            >
            
          
            Large screens
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/wear"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 2)"
            >
            
          
            Wear OS
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/chrome-os"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 3)"
            >
            
          
            ChromeOS devices
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/cars"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 4)"
            >
            
          
            Android for cars
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/tv"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 5)"
            >
            
              
              
            
          
            Android TV
          
          </a>
          
          
        </li>
        
      </ul>
    </li>
    
    <li class="devsite-footer-linkbox ">
    <h3 class="devsite-footer-linkbox-heading no-link">Releases</h3>
      <ul class="devsite-footer-linkbox-list">
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/about/versions/17"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 1)"
            >
            
          
            Android 17
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/about/versions/16"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 2)"
            >
            
          
            Android 16
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/about/versions/15"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 3)"
            >
            
          
            Android 15
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/about/versions/14"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 4)"
            >
            
          
            Android 14
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/about/versions/13"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 5)"
            >
            
          
            Android 13
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/about/versions/12"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 6)"
            >
            
          
            Android 12
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/about/versions/11"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 7)"
            >
            
              
              
            
          
            Android 11
          
          </a>
          
          
        </li>
        
      </ul>
    </li>
    
    <li class="devsite-footer-linkbox ">
    <h3 class="devsite-footer-linkbox-heading no-link">Documentation and Downloads</h3>
      <ul class="devsite-footer-linkbox-list">
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/studio/intro"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 1)"
            >
            
          
            Android Studio guide
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/guide"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 2)"
            >
            
          
            Developers guides
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/reference"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 3)"
            >
            
          
            API reference
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/studio"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 4)"
            >
            
          
            Download Studio
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="/ndk"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 5)"
            >
            
              
              
            
          
            Android NDK
          
          </a>
          
          
        </li>
        
      </ul>
    </li>
    
    <li class="devsite-footer-linkbox ">
    <h3 class="devsite-footer-linkbox-heading no-link">Support</h3>
      <ul class="devsite-footer-linkbox-list">
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//issuetracker.google.com/issues/new?component=190923&amp;template=841312"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 1)"
            >
            
          
            Report platform bug
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//issuetracker.google.com/issues/new?component=192697"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 2)"
            >
            
          
            Report documentation bug
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="//support.google.com/googleplay/android-developer"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 3)"
            >
            
          
            Google Play support
          
          </a>
          
          
        </li>
        
        <li class="devsite-footer-linkbox-item">
          
          <a href="https://g.co/userresearch/androiddeveloperfooter"
             class="devsite-footer-linkbox-link gc-analytics-event"
             data-category="Site-Wide Custom Events"
            
             data-label="Footer Link (index 4)"
            >
            
              
              
            
          
            Join research studies
          
          </a>
          
          
        </li>
        
      </ul>
    </li>
    
    </ul>
  </div>
  
</nav>
          
        </devsite-footer-linkboxes>
        <devsite-footer-utility class="devsite-footer">
          
            

<div class="devsite-footer-utility nocontent" data-nosnippet>
  
  
  <nav class="devsite-footer-sites" aria-label="Other Google Developers websites">
    <a href="https://developers.google.com/"
       class="devsite-footer-sites-logo-link gc-analytics-event"
       data-category="Site-Wide Custom Events"
       data-label="Footer Google Developers Link">
      <picture>
        
        <source srcset="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/lockup-google-for-developers-dark-theme.svg"
                media="(prefers-color-scheme: none)"
                class="devsite-dark-theme">
        
        <img class="devsite-footer-sites-logo"
             src="https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/lockup-google-for-developers.svg"
             loading="lazy"
             alt="Google Developers">
      </picture>
    </a>
    <ul class="devsite-footer-sites-list">
      
      <li class="devsite-footer-sites-item">
        <a href="//developer.android.com"
           class="devsite-footer-sites-link
                  gc-analytics-event"
           data-category="Site-Wide Custom Events"
         
           data-label="Footer Android Link"
         
         >
          Android
        </a>
      </li>
      
      <li class="devsite-footer-sites-item">
        <a href="//developer.chrome.com/home"
           class="devsite-footer-sites-link
                  gc-analytics-event"
           data-category="Site-Wide Custom Events"
         
           data-label="Footer Chrome Link"
         
         >
          Chrome
        </a>
      </li>
      
      <li class="devsite-footer-sites-item">
        <a href="//firebase.google.com"
           class="devsite-footer-sites-link
                  gc-analytics-event"
           data-category="Site-Wide Custom Events"
         
           data-label="Footer Firebase Link"
         
         >
          Firebase
        </a>
      </li>
      
      <li class="devsite-footer-sites-item">
        <a href="//cloud.google.com"
           class="devsite-footer-sites-link
                  gc-analytics-event"
           data-category="Site-Wide Custom Events"
         
           data-label="Footer Google Cloud Platform Link"
         
         >
          Google Cloud Platform
        </a>
      </li>
      
      <li class="devsite-footer-sites-item">
        <a href="//developers.google.com/products/"
           class="devsite-footer-sites-link
                  gc-analytics-event"
           data-category="Site-Wide Custom Events"
         
           data-label="Footer All products Link"
         
         >
          All products
        </a>
      </li>
      
    </ul>
  </nav>
  

  
  <nav class="devsite-footer-utility-links" aria-label="Utility links">
    
    <ul class="devsite-footer-utility-list">
      
      <li class="devsite-footer-utility-item
                 ">
        
        
        <a class="devsite-footer-utility-link gc-analytics-event"
           href="//policies.google.com/privacy"
           data-category="Site-Wide Custom Events"
           data-label="Footer Privacy link"
         >
          Privacy
        </a>
        
      </li>
      
      <li class="devsite-footer-utility-item
                 ">
        
        
        <a class="devsite-footer-utility-link gc-analytics-event"
           href="/license"
           data-category="Site-Wide Custom Events"
           data-label="Footer License link"
         >
          License
        </a>
        
      </li>
      
      <li class="devsite-footer-utility-item
                 ">
        
        
        <a class="devsite-footer-utility-link gc-analytics-event"
           href="/distribute/marketing-tools/brand-guidelines"
           data-category="Site-Wide Custom Events"
           data-label="Footer Brand guidelines link"
         >
          Brand guidelines
        </a>
        
      </li>
      
      <li class="devsite-footer-utility-item
                 glue-cookie-notification-bar-control">
        
        
        <a class="devsite-footer-utility-link gc-analytics-event"
           href="#"
           data-category="Site-Wide Custom Events"
           data-label="Footer Manage cookies link"
         
           aria-hidden="true"
         >
          Manage cookies
        </a>
        
      </li>
      
      <li class="devsite-footer-utility-item
                 devsite-footer-utility-button">
        
        <span class="devsite-footer-utility-description">Get news and tips by email</span>
        
        
        <a class="devsite-footer-utility-link gc-analytics-event"
           href="/updates"
           data-category="Site-Wide Custom Events"
           data-label="Footer Subscribe link"
         >
          Subscribe
        </a>
        
      </li>
      
    </ul>
    
    
<devsite-language-selector>
  <ul role="presentation">
    
    
    <li role="presentation">
      <a role="menuitem" lang="en"
        >English</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="de"
        >Deutsch</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="es_419"
        >Español – América Latina</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="fr"
        >Français</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="id"
        >Indonesia</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="it"
        >Italiano</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="pl"
        >Polski</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="pt_br"
        >Português – Brasil</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="vi"
        >Tiếng Việt</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="tr"
        >Türkçe</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ru"
        >Русский</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="he"
        >עברית</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ar"
        >العربيّة</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="fa"
        >فارسی</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="hi"
        >हिंदी</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="bn"
        >বাংলা</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="th"
        >ภาษาไทย</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="zh_cn"
        >中文 – 简体</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="zh_tw"
        >中文 – 繁體</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ja"
        >日本語</a>
    </li>
    
    <li role="presentation">
      <a role="menuitem" lang="ko"
        >한국어</a>
    </li>
    
  </ul>
</devsite-language-selector>

  </nav>
</div>
          
        </devsite-footer-utility>
        <devsite-panel>
          
        </devsite-panel>
        
      </section>
      </section>
    <devsite-sitemask></devsite-sitemask>
    <devsite-snackbar></devsite-snackbar>
    <devsite-tooltip ></devsite-tooltip>
    <devsite-heading-link></devsite-heading-link>
    <devsite-analytics>
      
        <script type="application/json" analytics>[]</script>
<script type="application/json" tag-management>{&#34;at&#34;: &#34;True&#34;, &#34;ga4&#34;: [{&#34;id&#34;: &#34;G-QFRN08RN6E&#34;, &#34;purpose&#34;: 0}], &#34;ga4p&#34;: [{&#34;id&#34;: &#34;G-QFRN08RN6E&#34;, &#34;purpose&#34;: 0}], &#34;gtm&#34;: [{&#34;id&#34;: &#34;GTM-KMSWPCJ&#34;, &#34;purpose&#34;: 0}], &#34;parameters&#34;: {&#34;internalUser&#34;: &#34;False&#34;, &#34;language&#34;: {&#34;machineTranslated&#34;: &#34;False&#34;, &#34;requested&#34;: &#34;en&#34;, &#34;served&#34;: &#34;en&#34;}, &#34;pageType&#34;: &#34;article&#34;, &#34;projectName&#34;: &#34;Wear OS 7.1&#34;, &#34;signedIn&#34;: &#34;False&#34;, &#34;tenant&#34;: &#34;android&#34;, &#34;recommendations&#34;: {&#34;sourcePage&#34;: &#34;&#34;, &#34;sourceType&#34;: 0, &#34;sourceRank&#34;: 0, &#34;sourceIdenticalDescriptions&#34;: 0, &#34;sourceTitleWords&#34;: 0, &#34;sourceDescriptionWords&#34;: 0, &#34;experiment&#34;: &#34;&#34;}, &#34;experiment&#34;: {&#34;ids&#34;: &#34;&#34;}}}</script>
      
    </devsite-analytics>
    
      <devsite-badger></devsite-badger>
    
    
    
    
<android-fully-clickable
    target="
        .android-case-study .devsite-landing-row-item,
        .android-editorial-and-updates-cards .devsite-card-content-wrapper,
        .android-editorial-and-updates-cards .devsite-landing-row-item,
        .android-grouped-resources .devsite-landing-row-item,
        .android-grouped-resources-contained--primary .devsite-landing-row-item,
        .android-grouped-resources-contained--secondary .devsite-landing-row-item,
        .android-grouped-resources-contained--tertiary .devsite-landing-row-item,
        .android-grouped-resources-uncontained--primary .devsite-landing-row-item,
        .android-grouped-resources-uncontained--secondary .devsite-landing-row-item,
        .android-grouped-resources-uncontained--tertiary .devsite-landing-row-item,
        .android-guide-cards .devsite-landing-row-item,
        .android-illustrated-resources-index .devsite-landing-row-item,
        .android-illustrated-resources-primary .devsite-landing-row-item,
        .android-illustrated-resources-secondary .devsite-landing-row-item,
        .android-illustrated-resources-secondary-small .devsite-landing-row-item,
        .android-illustrated-resources-tertiary .devsite-landing-row-item,
        .android-illustrated-resources-tertiary-small .devsite-landing-row-item,
        .android-promo .devsite-landing-row-item,
        .android-quick-link,
        .android-samples .devsite-card-wrapper,
        .fully-clickable"
    watch=".android-editorial-and-updates-cards, .android-samples, devsite-content"></android-fully-clickable>
    
<script nonce="YVghgYUU5cilyyn0vAMFdL4/5kktm9">
  
  (function(d,e,v,s,i,t,E){d['GoogleDevelopersObject']=i;
    t=e.createElement(v);t.async=1;t.src=s;E=e.getElementsByTagName(v)[0];
    E.parentNode.insertBefore(t,E);})(window, document, 'script',
    'https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/js/app_loader.js', '[3,"en",null,"/js/devsite_app_module.js","https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6","https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android","https://android-dot-devsite-v2-prod.appspot.com",1,null,["/_pwa/android/manifest.json","https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/images/video-placeholder.svg","https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/favicon.svg","https://www.gstatic.com/devrel-devsite/prod/v120d3c4e276f271b79aaf2dcc89d85cd9db6e92c926faacb6ab914495e98c4d6/android/images/lockup.png","https://fonts.googleapis.com/css?family=Google+Sans:400,500,600,700|Google+Sans+Text:400,400italic,500,500italic,600,600italic,700,700italic|Roboto+Mono:400,500,700&display=swap"],1,null,[1,6,8,12,14,17,21,25,50,52,63,70,75,76,80,87,91,92,93,97,98,100,101,102,103,104,105,107,108,109,110,112,113,116,117,118,120,122,124,125,126,127,129,130,131,132,133,134,135,136,138,140,141,147,148,149,151,152,156,157,158,159,161,163,164,168,169,170,179,180,182,183,186,191,193,196],"AIzaSyAP-jjEJBzmIyKR4F-3XITp8yM9T1gEEI8","AIzaSyB6xiKGDR5O3Ak2okS4rLkauxGUG7XP0hg","developer.android.com","AIzaSyAQk0fBONSGUqCNznf6Krs82Ap1-NV6J4o","AIzaSyCCxcqdrZ_7QMeLCRY20bh_SXdAYqy70KY",null,null,null,["Profiles__enable_developer_profile_benefits_ui_redesign","Profiles__enable_complete_playlist_endpoint","Profiles__enable_developer_profile_pages_as_content","TpcFeatures__proxy_prod_host","BookNav__enable_tenant_cache_key","DevPro__enable_vertex_credit_card","DevPro__enable_free_benefits","DevPro__enable_cloud_innovators_plus","Search__enable_ai_search_summaries","Concierge__enable_devsite_llm_tools","MiscFeatureFlags__gdp_dashboard_reskin_enabled","DevPro__enable_enterprise","Profiles__enable_completecodelab_endpoint","Cloud__enable_free_trial_server_call","Significatio__enable_by_tenant","Profiles__enable_targeted_hero","CloudShell__cloud_code_overflow_menu","Profiles__enable_playlist_community_acl","Profiles__enable_profile_collections","Profiles__enable_purchase_prompts","Concierge__enable_remove_info_panel_tags","TpcFeatures__enable_unmirrored_page_left_nav","Profiles__enable_join_program_group_endpoint","MiscFeatureFlags__enable_markdown_accept_header","DevPro__enable_g1_ineligible_redirect","Profiles__enable_completequiz_endpoint","DevPro__enable_embed_profile_creation","Profiles__enable_page_saving","Concierge__enable_actions_menu","MiscFeatureFlags__enable_explain_this_code","MiscFeatureFlags__enable_markdown_noindex_and_link_tags","Cloud__enable_legacy_calculator_redirect","MiscFeatureFlags__enable_variable_operator","Profiles__enable_awarding_url","DevPro__enable_nvidia_credits_card","Profiles__enable_callout_notifications","AIStudioInteractionsToggle__interactions_are_default","MiscFeatureFlags__enable_variable_operator_index_yaml","MiscFeatureFlags__enable_project_variables","Cloud__fast_free_trial","MiscFeatureFlags__fix_lower_breadcrumbs","ProgramGroups__enable_auto_enroll","EngEduTelemetry__enable_engedu_telemetry","Cloud__enable_cloud_shell","DevPro__enable_google_payments","MiscFeatureFlags__developers_footer_dark_image","MiscFeatureFlags__enable_llms_txt","Profiles__enable_auto_apply_credits","Profiles__enable_public_developer_profiles","Profiles__enable_recognition_badges","MiscFeatureFlags__enable_md_servepath_rendering","CloudShell__cloud_shell_button","Profiles__enable_developer_profiles_callout","MiscFeatureFlags__developers_footer_image","Search__enable_page_map","DevPro__remove_eu_tax_intake_form","MiscFeatureFlags__enable_firebase_utm","Analytics__enable_devpro_interaction_logging","DevPro__enable_developer_subscriptions","Home__enable_chatbot","Cloud__enable_cloudx_experiment_ids","Search__enable_suggestions_from_borg","DevPro__enable_g1_integration","Profiles__enable_user_type","MiscFeatureFlags__enable_explicit_template_dependencies","MiscFeatureFlags__remove_cross_domain_tracking_params","MiscFeatureFlags__enable_dark_theme","Profiles__enable_dashboard_curated_recommendations","Profiles__enable_release_notes_notifications","DevPro__enable_devpro_offers","MiscFeatureFlags__enable_appearance_cookies","DevPro__enable_firebase_workspaces_card","Profiles__enable_stripe_subscription_management","Cloud__enable_cloud_shell_fte_user_flow","Search__enable_ai_search_summaries_for_all","Cloud__cache_serialized_dynamic_content","Analytics__enable_clearcut_logging","MiscFeatureFlags__enable_framebox_badge_methods","Search__enable_ai_eligibility_checks","Cloud__enable_cloud_dlp_service","Experiments__reqs_query_experiments","MiscFeatureFlags__enable_view_transitions","DevPro__enable_code_assist","DevPro__enable_credits_banner","Search__enable_dynamic_content_confidential_banner","DevPro__enable_devsite_captcha","DevPro__enable_google_one_card","SignIn__enable_l1_signup_flow","Profiles__require_profile_eligibility_for_signin","Concierge__enable_pushui","DevPro__enable_google_payments_buyflow"],null,null,"AIzaSyBLEMok-5suZ67qRPzx0qUtbnLmyT_kCVE","https://developerscontentserving-pa.googleapis.com","AIzaSyCM4QpTRSqP5qI4Dvjt4OAScIN8sOUlO-k","https://developerscontentsearch-pa.googleapis.com",2,4,null,"https://developerprofiles-pa.googleapis.com",[3,"android","Android Developers","developer.android.com",null,"android-dot-devsite-v2-prod.appspot.com",null,null,[null,1,null,null,null,null,null,null,null,null,null,[1],null,null,null,null,null,null,[1],[1,null,null,[1,20],"/recommendations"],null,null,null,[1,null,1],[1,1,null,1,1],null,null,null,null,[1],[1]],null,[18,null,null,null,null,null,"/images/lockup.png","/images/touchicon-180.png",null,null,null,null,null,null,null,null,null,null,null,null,null,2,null,null,null,"/images/lockup-dark-theme.png",[]],[],null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,[6,1,14,15,20,22,23,28,29,37,43],null,[[],[1,1]],[[null,null,null,null,null,null,null,[["G-QFRN08RN6E"],null,null,[["G-QFRN08RN6E",1]]],null,null,null,null,1],null,[[1,1],[2,2]]],null,4,null,null,null,null,null,null,null,null,null,null,null,null,null,"android.devsite.google"],null,"pk_live_5170syrHvgGVmSx9sBrnWtA5luvk9BwnVcvIi7HizpwauFG96WedXsuXh790rtij9AmGllqPtMLfhe2RSwD6Pn38V00uBCydV4m",1,1,"https://developerscontentinsights-pa.googleapis.com","AIzaSyCg-ZUslalsEbXMfIo9ZP8qufZgo3LSBDU","AIzaSyDxT0vkxnY_KeINtA4LSePJO-4MAZPMRsE","https://developers.googleapis.com",null,null,"AIzaSyBQom12tzI-rybN7Sf-KfeL4nwm-Rf7PmI\n",null,null,"https://developers.googleapis.com"]')
  
</script>

    <devsite-a11y-announce></devsite-a11y-announce>
  </body>
</html>