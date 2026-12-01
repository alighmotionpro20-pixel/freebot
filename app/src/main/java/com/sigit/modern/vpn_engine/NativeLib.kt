package com.sigit.modern.vpn_engine

// Native method declarations for libdarktunnel (sing-box-lx Go core via JNI)
// These are loaded from libgojni.so at runtime

external fun nativeLibdarktunnelInit()
external fun nativeLibdarktunnelNewCa(configJson: String): Long
external fun nativeLibdarktunnelNewMa(tunFd: Long, configJson: String, mtu: Long, unk1: Long, proxyType: String): Long
external fun nativeLibdarktunnelStart(maRef: Long, configJson: String)
external fun nativeLibdarktunnelStop(maRef: Long)
