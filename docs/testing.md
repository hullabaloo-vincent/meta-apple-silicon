# Testing: boot the real path, headlessly

The rule that saves the most time is to test the UEFI boot path, not `-kernel`.
A `-kernel` boot hands the guest a device tree and skips firmware entirely,
which hides the ACPI class of bugs (README trap 2) that only appear under the
boot you actually ship. If you take one thing from this file: always boot
through edk2 firmware.

## Boot under QEMU (edk2 UEFI, the real path)

You need an aarch64 edk2 build, meaning the `QEMU_EFI` code plus vars. Most
distros package it as `edk2-aarch64` or `AAVMF`, or under
`/usr/share/edk2/aarch64/`.

```bash
IMG=path/to/core-image-base-apple-silicon-vm.rootfs.wic.qcow2
FW=/usr/share/edk2/aarch64/QEMU_EFI-silent-pflash.raw
cp /usr/share/edk2/aarch64/vars-template-pflash.raw vars.raw

qemu-system-aarch64 -M virt -cpu max -m 3072 -smp 4 \
  -drive if=pflash,format=raw,file="$FW",readonly=on \
  -drive if=pflash,format=raw,file=vars.raw \
  -drive file="$IMG",if=virtio,format=raw,snapshot=on \
  -device virtio-gpu-pci -device qemu-xhci -device usb-kbd -device usb-tablet \
  -netdev user,id=n0 -device virtio-net-pci,netdev=n0 \
  -serial mon:stdio
```

- `-cpu max` matters. Older emulated cores crash some edk2 builds.
- `snapshot=on` keeps the image immutable across test boots.
- Use USB HID (`usb-kbd` and `usb-tablet`) for input. Plain `virtio-keyboard`
  and `virtio-tablet` need `CONFIG_VIRTIO_INPUT`, which not every kernel config
  enables. USB HID works with the stock desktop set.

## Prove pixels are actually drawn

Log lines prove a driver loaded. They do not prove anything reached the screen.
Capture the framebuffer and look at it:

```bash
# add:  -monitor unix:mon.sock,server,nowait   to the QEMU line above, then
printf 'screendump out.ppm\n' | socat - UNIX-CONNECT:mon.sock
```

A cheap "did it boot to graphics" check is the fraction of non black pixels in
`out.ppm`. The parent project ships a `screenshot-vm.sh` that automates this.
The logic is about 30 lines of stdlib Python: parse the P6 PPM, count non black
pixels.

## Drive the UI with scripted input

QEMU's monitor can inject input, which lets you test interaction headlessly.
Screenshots alone cannot do that.

- `mouse_move X Y` takes absolute coordinates, 0 to 32767 on each axis. Scale
  from pixels with `px*32767/width`. It needs an absolute pointer, so
  `usb-tablet`.
- `mouse_button 1` then `mouse_button 0` is a click.
- `sendkey a`, `sendkey ret`, `sendkey meta_l-spc`. Joining key names with a
  dash presses them together.

One caveat learned the hard way: libinput defers its initial device scan, so
the compositor's input source can sleep until the first kernel input event
arrives. Send one throwaway event after boot, such as `sendkey ctrl` or a
`mouse_move`, before your real test steps. Otherwise the first few get eaten.

## Under UTM (interactive)

Import the `.wic.qcow2` and uncheck "Use Apple Virtualization". The emulated
QEMU backend is the one whose CPU implements the page granule the VM kernel
expects. The Apple Virtualization backend will not boot a 4K guest kernel built
for the emulated target.
