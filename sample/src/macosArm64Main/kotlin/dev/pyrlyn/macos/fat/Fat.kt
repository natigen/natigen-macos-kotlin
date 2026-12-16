package dev.pyrlyn.macos.fat

import kotlinx.cinterop.*

@OptIn(ExperimentalForeignApi::class)
fun layoutMatches(): Boolean = sizeOf<fat_header>() == 8L && sizeOf<fat_arch>() == 20L && sizeOf<fat_arch_64>() == 32L &&
    FAT_MAGIC == 0xcafebabeu && FAT_MAGIC_64 == 0xcafebabfu
