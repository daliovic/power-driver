# Gear Detection — Citroën C1 1.0 (2011)

## Vehicle Specs

| Parameter | Value |
|---|---|
| Engine | 1KR-FE 1.0L 3-cyl |
| Gearbox | C550 5-speed manual |
| Final Drive | 3.944 |
| Stock Tyres | 155/65 R14 |
| Tyre Circumference | 1.750 m |

## Gear Ratios

| Gear | Ratio | Overall (× Final Drive) |
|---|---|---|
| 1st | 3.545 | 13.981 |
| 2nd | 1.913 | 7.545 |
| 3rd | 1.310 | 5.167 |
| 4th | 0.973 | 3.838 |
| 5th | 0.804 | 3.171 |
| Reverse | 3.214 | — |

## Detection Method

Divide **Engine RPM** by **Vehicle Speed (km/h)**. Each gear produces a unique ratio:

| Gear | RPM ÷ Speed | Detection Range |
|---|---|---|
| 1st | ~133 | > 102.5 |
| 2nd | ~72 | 60.5 – 102.5 |
| 3rd | ~49 | 42.9 – 60.5 |
| 4th | ~37 | 33.4 – 42.9 |
| 5th | ~30 | < 33.4 |

> **Edge case:** If speed < 3 km/h or RPM < 600, display **N** (neutral/stopped) to avoid division errors.

## Formula (Pseudocode)

```
value = RPM / Speed_kmh

if Speed < 3 OR RPM < 600:
    gear = "N"
elif value > 102.5:
    gear = 1
elif value > 60.5:
    gear = 2
elif value > 42.9:
    gear = 3
elif value > 33.4:
    gear = 4
else:
    gear = 5
```

## Speed Reference Table

Expected speed (km/h) at given RPM per gear:

| Gear | 1000 RPM | 1500 RPM | 2000 RPM | 2500 RPM | 3000 RPM |
|---|---|---|---|---|---|
| 1st | 7.5 | 11.3 | 15.0 | 18.8 | 22.5 |
| 2nd | 13.9 | 20.9 | 27.8 | 34.8 | 41.8 |
| 3rd | 20.3 | 30.5 | 40.6 | 50.8 | 61.0 |
| 4th | 27.4 | 41.0 | 54.7 | 68.4 | 82.1 |
| 5th | 33.1 | 49.7 | 66.2 | 82.8 | 99.3 |

## RPM Zones & Shift Advice

| Zone | RPM Range | Status |
|---|---|---|
| Lugging ⚠️ | < 1500 | Too low under load — downshift |
| Good | 1500 – 2000 | Fine for light cruising on flat roads |
| Optimal | 2000 – 2500 | Best fuel economy shift zone |
| Spirited | 2500 – 3500 | Use for hills, merging, acceleration |
| High | 3500 – 5500 | High fuel use, more engine wear |
| Redline | > 6000 | Approaching 6500 RPM limit |

### Shift-Up Suggestion

If RPM > 2500 and gear < 5, suggest shifting up. Calculate the RPM you'd land in:

```
next_gear_rpm = Speed × overall_ratio[next_gear] × 1000 / (tyre_circ × 60)
```

Only suggest if `next_gear_rpm >= 1500` (to avoid lugging).

> **Why 2500 and not 3000?** The 1KR-FE is a small NA engine with peak torque at 3600 RPM. For daily city driving, shifting at 2200–2500 RPM gives the best fuel economy without lugging. Reserve 2500–3000+ RPM shifts for uphill, merging, or when you need more power. Going above 3000 routinely wastes fuel with little benefit.

### Shift-Down Warning

If RPM < 1500 and speed > 5 km/h, warn about lugging and suggest downshift.

## OBD2 PIDs Used

| PID | Hex | Description |
|---|---|---|
| Vehicle Speed | `01 0D` | km/h (standard OBD2) |
| Engine RPM | `01 0C` | RPM (standard OBD2) |

## Notes

- These calculations assume **stock 155/65 R14 tyres**. If you change tyre size, recalculate the circumference: `circ = 2 × π × ((width_mm × aspect / 1000) + (rim_inches × 25.4 / 2000))`
- OBD Vehicle Speed may differ slightly from GPS speed — the detection thresholds have enough margin to handle small differences.
- During clutch engagement (shifting), values will briefly be unreliable — consider adding a small debounce/delay before updating the displayed gear.
