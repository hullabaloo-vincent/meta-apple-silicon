SUMMARY = "U-Boot (Asahi fork) for Apple Silicon"
DESCRIPTION = "Provides UEFI on Apple Silicon so a standard UEFI bootloader \
(systemd-boot) can load the kernel. This is a stub: the recipe is a scaffold \
and still needs a pinned SRCREV and verification. See docs/porting.md."
LICENSE = "GPL-2.0-or-later"
LIC_FILES_CHKSUM = "file://Licenses/README;md5=2ca5f2c35c8cc335f0a19756634782f1"

SRC_URI = "git://github.com/AsahiLinux/u-boot.git;protocol=https;branch=asahi;name=uboot"
SRCREV = "${AUTOREV}"
PV = "2024.01+git"
S = "${UNPACKDIR}/git"

COMPATIBLE_MACHINE = "^apple-silicon$"
UBOOT_MACHINE = "apple_m1_defconfig"

# Wire this to oe-core's u-boot.inc once the SRCREV is pinned and the defconfig
# is confirmed to build under this toolchain.
