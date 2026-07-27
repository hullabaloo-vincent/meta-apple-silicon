# Status: what actually works

Last updated 2026-07-27. This file is the contract. It uses three levels of
evidence, because they are not the same thing.

- **Verified here.** Checked against this layer, standalone.
- **Proven upstream.** The equivalent code boots in woolybearOS, the parent
  project this was extracted from, but under its own distro config.
- **Untested.** Nobody has run it.

## `apple-silicon-vm`

### Verified here (standalone, stock oe-core, no custom distro)

| Check | Result |
|---|---|
| Layer parses, registers, priority correct | pass |
| `linux-asahi` recipe visible and selected as `virtual/kernel` | pass |
| Machine selected config fragment resolves (`apple-silicon-vm.cfg`, not another machine's) | pass |
| `WKS_FILE`, `KERNEL_IMAGETYPE`, `SRCREV` resolve | pass |
| `m1n1` and `u-boot-asahi` correctly excluded on this machine via `COMPATIBLE_MACHINE` | pass |
| Full `core-image-base` task graph resolves, all 6,125 tasks, 0 errors (`bitbake -n`) | pass |
| Asahi kernel `SRC_URI` and `SRCREV` fetch | pass |

### Not verified here

No image has been compiled or booted from this layer. A full build from cold
sstate is a 5 to 8 hour cross toolchain bootstrap, and it has not been run. The
dry run proves every recipe, dependency and task in the graph resolves. It does
not prove the kernel compiles or the image boots.

### Proven upstream (strong, but not the same thing)

woolybearOS boots the same Asahi tree at the same pinned SRCREV, built from a
recipe with the same structure and the same two fixes this layer carries
(`S = "${UNPACKDIR}/${BP}"` and machine selected fragments), on the same 4K and
ACPI config:

    uname -r → 7.0.13-woolybear-00791-g030248d39b40

So the kernel recipe pattern is known good. What is unverified is this layer's
standalone packaging of it under stock oe-core.

If you build this, please open an issue whether it works or not. A first build
report is the most useful contribution right now.

- **Page size:** 4K. See README trap 1.
- **Boot:** UEFI via edk2 pflash, not `-kernel`.
- **Kernel config:** `apple-silicon-vm.cfg`. 4K pages, full ACPI set, virtio
  gpu, input, net and blk, simpledrm plus EFI framebuffer, framebuffer console.
- **Verified on:** UTM (emulated, with "Use Apple Virtualization" unchecked)
  and headless QEMU with edk2 firmware.

## `apple-silicon`: work in progress

Scaffolded, not built. The machine conf and kernel recipe exist. The boot chain
does not. Concretely missing:

| Piece | State |
|---|---|
| `m1n1` recipe | stub, needs the build plus boot.bin assembly |
| `u-boot` (Asahi fork) recipe | stub, needs `apple_m1_defconfig` and a pinned SRCREV |
| boot bundle | not written. The `update-m1n1` equivalent: m1n1 plus Apple DTs plus u-boot.bin into boot.bin |
| 16K kernel fragment | not written. `apple-silicon.cfg` with the Asahi platform driver set, GPU off initially |
| `apple-silicon.wks` | not written. Per OS ESP plus root, sized for vendorfw |
| vendorfw initramfs hook | not written. Loads `firmware.cpio` so WiFi exists at boot |
| GPU (`drm/asahi`) | not attempted. Needs kernel Rust machinery, which is a Yocto gap |
| audio | intentionally absent until speaker safety ships, because it can damage hardware |

See [porting.md](porting.md) for the order to build these in.

## Known hard problems

- **Kernel Rust in Yocto.** `CONFIG_RUST`, and therefore the `drm/asahi` GPU
  driver, needs a kernel matched rustc and bindgen inside the kernel build.
  OpenEmbedded does not ship this out of the box for the LTS releases this
  layer targets. Budget real time. It may gate GPU acceleration for a while.
- **M3 and M4.** Upstream Asahi support for the newest chips lags. This layer
  targets the M1 and M2 generation. The VM machine covers everything else.
- **No prior art.** When bare metal bring up breaks, there is no forum thread
  that matches. You are debugging integration nobody has done before. The
  serial console (`ttySAC0`) is your lifeline.
