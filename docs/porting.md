# Porting guide: Apple Silicon bare metal bring up

## What exists today

| Piece | State |
|---|---|
| [apple-silicon.conf](../meta-apple-silicon/conf/machine/apple-silicon.conf) | Written. cortex-a78 tune, s5l UART (`ttySAC0`), no linux-firmware in images because the installer extracts vendor firmware from macOS, which is the Asahi model |
| [linux-asahi_git.bb](../meta-apple-silicon/recipes-kernel/linux/linux-asahi_git.bb) | Written. AsahiLinux/linux at pinned `030248d3`, kconfig built from scratch via `merge_config.sh` with no kernel-yocto metadata, so the config is ours. Never compiled. |
| installer/ | `make-asahi-pack.sh`, `installer_data.json.in`, `serve-local.sh`, `bootstrap.sh`. The asahi-installer pack path, captured earlier |
| wic layout | The VM ESP layout exists. apple-silicon needs its own, since on Apple hardware each OS owns its ESP |
| m1n1 and U-Boot recipes | Missing |
| 16K kernel fragment | Missing. A bare metal 16K Asahi fragment is needed |
| Audio | Deliberately absent behind the speaker safety gate |

The boot chain to reproduce is iBoot2, then m1n1 stage 2, then U-Boot (Asahi
fork), then a bootloader, then a 16K kernel. One decision changed from the old
sketch: use systemd-boot rather than GRUB. U-Boot provides UEFI, and
systemd-boot is exactly what apple-silicon-vm already boots through, so the
whole distro has one bootloader story instead of two.

## Sequence: VM first, hardware last

The thing that removes most of the risk is that most of Pillar 2 needs no Mac
at all. The kernel fork, the patch workflow, the config machinery, even the
boot chain recipes can be built and mostly proven against the VM and compile
gates. Hardware enters at step 5, once everything around it is known good.

### P2.0: apple-silicon-vm boots our kernel fork (the pivotal move, about a day)

Switch apple-silicon-vm from `linux-yocto` to `linux-asahi`. Relax
`COMPATIBLE_MACHINE` and add the existing `apple-silicon-vm.cfg` 4K, virtio and
ACPI fragment to its merge list. From then on every boot of the daily image
exercises the fork. Self determination stops being a bare metal aspiration and
becomes the kernel under everything, rebased on our schedule. Gate:
apple-silicon-vm boots, ui checks pass, `uname -r` shows your kernel.

### P2.1: the patch workflow (same week)

A `patches/` dir applied in recipe. The first carried patch sets `localversion`
to your distro tag. Add `docs/kernel-patching.md` with the exact rebase
procedure: fetch asahi, rebase the series, bump SRCREV, rebuild. Success here
is social, not technical. Carrying a fix has to be routine.

### P2.2: Rust in kernel spike (timeboxed, findings matter more than code)

`CONFIG_RUST` needs a kernel matched rustc and bindgen inside the kernel build,
machinery Yocto does not ship in Wrynose. This same machinery gates
`drm/asahi`, since the GPU driver is Rust, so the spike answers two questions at
once. Timebox it. If it turns out to be deep, document and defer. It must not
block P2.3.

### P2.3: author the boot chain, compile gated (no hardware yet)

1. `u-boot-asahi` recipe: AsahiLinux/u-boot, `apple_m1_defconfig`, pinned.
2. `m1n1` recipe: plain make, pinned.
3. `boot-bundle`: replicate Asahi's `update-m1n1` assembly, which is m1n1 plus
   all Apple devicetrees from linux-asahi plus u-boot.bin into `boot.bin`. Ours,
   in a recipe, not a script on somebody's laptop.
4. `apple-silicon.cfg`: 16K pages, Asahi platform drivers, GPU off. Start with
   the simpledrm framebuffer so display works unaccelerated. Your compositor
   runs on llvmpipe until P2.5.
5. `apple-silicon.wks`: per OS ESP plus root, sized for vendorfw.
6. A tiny initramfs hook to load `vendorfw/firmware.cpio`, so WiFi exists at
   boot.

Gate: `MACHINE=apple-silicon bitbake wb-image-desktop` completes. That is only
a compile gate, but it forces every recipe, dependency and layout decision.

### P2.4: first metal boot (your Mac enters the loop)

`make-asahi-pack.sh` consumes the bitbake artifacts, you serve them locally,
then run asahi-installer on the M1. It resizes APFS non destructively, but back
the machine up first. Success looks like your distro in the boot picker, your
compositor on software rendering, WiFi up via extracted firmware, and serial
(`ttySAC0`) usable for rescue. Expect iteration here. This is the step that
cannot be simulated.

### P2.5: GPU acceleration (`drm/asahi`)

Needs P2.2's Rust machinery. Until it lands the desktop is honest llvmpipe,
which is usable but not fast. This is the longest pole after first boot.

### P2.6: audio, last

Speakers stay disabled, meaning no macaudio module, until a speaker safety
daemon (a speakersafetyd port) ships. This is Asahi's rule and it is adopted
wholesale, because getting it wrong can physically destroy speakers. The
ordering is not negotiable.

## Risks named up front

- **No prior art.** A first of its kind BSP means every failure is ours to
  debug. No forum thread will match.
- **Kernel Rust in Yocto** (P2.2 and P2.5) is the deepest unknown, possibly
  weeks.
- **M3 and M4 are unsupported** upstream. This plan targets the M1 in hand, and
  the VM covers the rest.
- **Installer round trips need the physical machine** and patience. The serial
  console is the safety net.
- **Firmware licensing.** Never redistribute Apple firmware. Extraction at
  install time only, which is already the design.
