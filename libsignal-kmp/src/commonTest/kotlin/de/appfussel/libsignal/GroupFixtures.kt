package de.appfussel.libsignal

// sender key + group message from samus, made once with libsignal 0.106.0
// distribution id: 0b2f5c3e-6d1a-4f8e-9c7b-2a1d3e4f5a6b
// text: "By the power of grayskull!"

class GroupFixture(val distribution: String, val message: String)

val recordedGroup = GroupFixture(
    distribution = "330a100b2f5c3e6d1a4f8e9c7b2a1d3e4f5a6b109dbd89e406180022200114d7be14259e8fa0aea94ab5a8732eb31c412f171ca506953b111a561137ed2a2105897f29123f804afef1f3cd6d39ab67a3afc931f10744636a6eead5ca3d6e834e",
    message = "330a100b2f5c3e6d1a4f8e9c7b2a1d3e4f5a6b109dbd89e40618002220bec577119536a4170c393e853b98f874364e8ee707182212e11a0d71a53d9c93bd60747eb64b2a4af26e43fb6586680f99bcd9fa32889ffbfc207d4fd69b377eead0676669768753c36168d2ef944c8917f1fa2a0ab85c86af83c03941541d8a"
)
