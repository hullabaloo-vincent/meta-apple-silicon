# Building this layer

No kas config is shipped. The layer is plain OpenEmbedded metadata and works
with whatever you already use, whether that is kas, bitbake-layers, or a manual
bblayers.conf. Below is the minimal setup used to verify it.

## Minimal standalone build

You need an `openembedded-core` checkout, on branch `wrynose` or `scarthgap`,
and its bundled `bitbake`.

```bash
OE=/path/to/openembedded-core
BSP=/path/to/yocto-bsp-apple-silicon
mkdir -p ~/as-build/conf && cd ~/as-build

cat > conf/bblayers.conf <<CONF
POKY_BBLAYERS_CONF_VERSION = "2"
BBPATH = "\${TOPDIR}"
BBFILES ?= ""
BBLAYERS ?= " $OE/meta $BSP/meta-apple-silicon "
CONF

cat > conf/local.conf <<CONF
MACHINE = "apple-silicon-vm"
PACKAGE_CLASSES = "package_ipk"
CONF_VERSION = "2"
CONF

export PATH=$OE/../bitbake/bin:$PATH
export BBPATH=$PWD BUILDDIR=$PWD
bitbake core-image-base
```

It bootstraps a full cross toolchain from nothing, so the first build takes a
while. Later builds are fast thanks to sstate.

## Verify without a full build (minutes, not hours)

These are the checks run against this layer. They are worth repeating after any
edit.

```bash
bitbake-layers show-layers                 # layer registers
bitbake-layers show-recipes | grep asahi   # recipes visible
bitbake -e virtual/kernel | grep -E '^PN=|^KERNEL_CONFIG_FRAGMENTS='
bitbake -n core-image-base                 # whole task graph resolves
bitbake -c fetch linux-asahi               # SRC_URI and SRCREV valid
```
