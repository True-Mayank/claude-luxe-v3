// bridge.js - Native Android Bridge
"use strict";

const nativeBridge = () => {
  try {
    return (typeof isNativeAndroid === "function" && isNativeAndroid()) ? window.LuxeAndroid : null;
  } catch { return null; }
};

// Export for modules
export const LuxeAndroid = {
  isNative: () => !!nativeBridge(),
  
  // Folder Management
  pickMusicFolder: () => nativeBridge()?.pickMusicFolder?.(),
  rescanMusicFolder: () => nativeBridge()?.rescanMusicFolder?.(),
  forgetMusicFolder: () => nativeBridge()?.forgetMusicFolder?.(),
  
  // Playback Control
  nativePlayQueue: (queueJson, index, repeat) => nativeBridge()?.nativePlayQueue?.(queueJson, index, repeat),
  nativePlay: () => nativeBridge()?.nativePlay?.(),
  nativePause: () => nativeBridge()?.nativePause?.(),
  nativeNext: () => nativeBridge()?.nativeNext?.(),
  nativePrevious: () => nativeBridge()?.nativePrevious?.(),
  nativeStop: () => nativeBridge()?.nativeStop?.(),
  nativeSeek: (positionMs) => nativeBridge()?.nativeSeek?.(positionMs),
  nativeSetRepeat: (repeat) => nativeBridge()?.nativeSetRepeat?.(repeat),
  nativeSetShuffle: (shuffle) => nativeBridge()?.nativeSetShuffle?.(shuffle),
  nativeSetEffects: (json) => nativeBridge()?.nativeSetEffects?.(json),
  nativeUpdateQueue: (queueJson, index) => nativeBridge()?.nativeUpdateQueue?.(queueJson, index),
  
  // Visualizer
  setVisualizer: (enabled) => nativeBridge()?.setVisualizer?.(enabled),
  hasAudioPermission: () => nativeBridge()?.hasAudioPermission?.() ?? false,
  requestAudioPermission: () => nativeBridge()?.requestAudioPermission?.(),
  
  // Screen/Volume
  keepScreenOn: (enabled) => nativeBridge()?.keepScreenOn?.(enabled),
  getSystemVolume: () => nativeBridge()?.getSystemVolume?.() ?? 0.5,
  setSystemVolume: (value) => nativeBridge()?.setSystemVolume?.(value),
  getScreenBrightness: () => nativeBridge()?.getScreenBrightness?.() ?? 0.5,
  setScreenBrightness: (value) => nativeBridge()?.setScreenBrightness?.(value),
  
  // Haptic
  haptic: (kind) => nativeBridge()?.haptic?.(kind),
  
  // File Operations
  renameSong: (id, newBaseName) => nativeBridge()?.renameSong?.(id, newBaseName),
  deleteSongs: (idsJson) => nativeBridge()?.deleteSongs?.(idsJson),
  
  // Callbacks (implemented by native)
  onFolderSelected: (payload) => {},
  onNativeArtworkUpdated: (id, artwork) => {},
  onNativeSongMetadataUpdated: (songData) => {},
  onNativeStatus: (message) => {},
  onError: (message) => {},
  onFolderCleared: () => {},
  onSongRenamed: (payload) => {},
  onSongsDeleted: (payload) => {},
  onAudioPermission: (granted) => {},
};

// Initialize native readiness
if (nativeBridge()) {
  document.documentElement.classList.add("android-native");
  window.dispatchEvent(new CustomEvent("luxe:native-ready"));
}