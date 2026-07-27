SUMMARY = "The Asahi Linux kernel for Apple Silicon"
DESCRIPTION = "Tracks AsahiLinux/linux (branch 'asahi'). This recipe builds it \
under OpenEmbedded with a config built from scratch: arm64 defconfig plus \
platform fragments, merged explicitly, with no kernel-yocto metadata."
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=6bc538ed5bd9a7fc9398086aedcd7e46"

inherit kernel

SRC_URI = " \
    git://github.com/AsahiLinux/linux.git;protocol=https;branch=asahi;name=kernel \
"
# Fragments are machine selected, never global. The VM needs 4K pages and bare
# metal needs 16K. Handing one machine the other's fragment produces a kernel
# that hangs with no output.
SRC_URI:append:apple-silicon-vm = " file://apple-silicon-vm.cfg"

# Pin the SRCREV. The asahi branch moves fast. Update this to a current asahi
# HEAD before first use.
SRCREV = "030248d39b401c94695c9f7df2fed630d35120cd"
LINUX_VERSION ?= "6.x"
PV = "${LINUX_VERSION}+git"

# S must point at the unpacked git tree so kernel.bbclass moves it into
# work-shared/<machine>/kernel-source. The modern git fetcher unpacks to
# ${UNPACKDIR}/${BP}, and ${UNPACKDIR}/git is now a hard QA error. Getting this
# wrong yields "merge_config.sh: No such file or directory" at do_configure.
S = "${UNPACKDIR}/${BP}"

# Empty by default so a machine with no fragment builds plain arm64 defconfig
# rather than silently inheriting another machine's page size.
KERNEL_CONFIG_FRAGMENTS ?= ""
KERNEL_CONFIG_FRAGMENTS:apple-silicon-vm = "${UNPACKDIR}/apple-silicon-vm.cfg"

do_configure:prepend() {
    cd ${S}
    ARCH=arm64 scripts/kconfig/merge_config.sh -m \
        arch/arm64/configs/defconfig \
        ${KERNEL_CONFIG_FRAGMENTS}
    mv .config ${B}/.config || true
}
# A fragment change must force a reconfigure.
do_configure[vardeps] += "KERNEL_CONFIG_FRAGMENTS"
