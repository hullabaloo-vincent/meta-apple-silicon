SUMMARY = "m1n1, the Asahi Linux bootloader for Apple Silicon"
DESCRIPTION = "Stage 2 bootloader in the Apple Silicon chain (iBoot2 -> m1n1 \
-> U-Boot). Sets up the machine and chainloads a UEFI payload. This is a stub: \
the build works, but the boot bundle assembly is not wired yet. See \
docs/porting.md."
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=b1e01b26bacfc2232046c90a330332b3"

SRC_URI = "git://github.com/AsahiLinux/m1n1.git;protocol=https;branch=main;name=m1n1"
# Pin before use. Floating revs are irreproducible.
SRCREV = "${AUTOREV}"
PV = "1.4+git"

inherit deploy
COMPATIBLE_MACHINE = "^apple-silicon$"

# RELEASE=1 produces the shippable m1n1.bin. CHAINLOADING=1 builds the variant
# that hands off to U-Boot.
do_compile() {
    oe_runmake -C ${S} RELEASE=1 CHAINLOADING=1
}

do_deploy() {
    install -d ${DEPLOYDIR}
    install -m 0644 ${S}/build/m1n1.bin ${DEPLOYDIR}/
}
addtask deploy after do_compile before do_build

# TODO(porting): a boot-bundle recipe must concatenate m1n1.bin, the Apple
# device trees from linux-asahi, and u-boot-nodtb.bin into the boot.bin that
# gets written to the ESP.
