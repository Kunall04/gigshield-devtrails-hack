# GigShield — AI-Powered Parametric Income Insurance for Q-Commerce Delivery Workers

> *"When the storm hits Zone 7, GigShield already knows. Your payout is ready before you even get home."*

---

## The Problem We're Solving

India's Q-Commerce delivery workers — the people keeping Blinkit, Zepto, and Swiggy Instamart running — operate inside a tight 2km dark-store radius and earn on a per-delivery, per-hour basis. Their entire livelihood depends on uninterrupted outdoor mobility.

External disruptions like extreme rainfall, hazardous AQI levels, sudden curfews, or road closures don't just slow them down — they wipe out their income for that day entirely. A worker earning ₹800/week can lose ₹150–₹250 in a single disrupted day with no safety net.

**Currently, no structured financial protection exists for this income loss.**

The existing insurance market either ignores gig workers entirely or offers products misaligned with their weekly earning cycle, their hyperlocal work geography, and their inability to file manual claims.

---

## Why Q-Commerce Workers Specifically?

We deliberately chose **Q-Commerce (Blinkit/Zepto/Swiggy Instamart)** over Food Delivery for three concrete reasons:

| Factor | Food Delivery (Generic) | Q-Commerce (Our Persona) |
|---|---|---|
| Work radius | City-wide, variable | Fixed 2km dark-store zone |
| Income model | Per order, spread out | High-frequency, time-compressed |
| Disruption impact | Partial slowdown | Near-total halt (10-min model breaks) |
| Hyperlocal data fit | Weak | Strong — zone boundaries are known |

The fixed dark-store zone radius is the key insight. It makes hyperlocal risk modeling **technically precise**, not just a buzzword. We know exactly which zone a worker belongs to, which means triggers, pricing, and fraud detection can all be zone-scoped.

---

## Real-World Persona Scenarios

### Scenario 1: Monsoon Flooding — Zone-Level Halt
> Ravi works out of the Blinkit dark store in Andheri West, Mumbai. On a Tuesday afternoon, rainfall hits 22mm/hr in his zone. Simultaneously, 7 out of 9 active workers in his zone go GPS-inactive within 30 minutes. GigShield's dual-trigger fires. Ravi's ₹280 weekly coverage payout is processed to his UPI ID within 4 minutes. He receives a notification: *"Disruption detected in your zone. ₹280 credited."* He filed nothing.

### Scenario 2: AQI Emergency — Predictive Pre-Alert
> It's 9 PM in Delhi. The ML model predicts AQI in Rohini Zone will cross 400 by 7 AM tomorrow based on wind patterns and historical data. GigShield sends Priya a pre-alert at 9:30 PM: *"High disruption risk tomorrow morning in your zone. Your ₹320 coverage is pre-staged and ready."* When AQI hits 412 at 7:15 AM and zone activity collapses, the payout is already in motion — zero latency, zero manual action.

### Scenario 3: Sudden Curfew — Social Disruption Trigger
> A local political event causes an unannounced traffic restriction across two delivery zones in Pune. Order volume in those zones drops 65% within 45 minutes. The behavioral signal confirms the external signal. Workers in those zones receive partial payouts proportional to the coverage window (e.g., 4-hour disruption = 50% of daily coverage cap).

---

## The Core Innovation: Dual-Trigger Validation System

This is the technical and business heart of GigShield. Most parametric insurance systems use a **single external signal** (it rained → pay out). This creates two problems: false positives (it rained lightly but workers were fine) and easy fraud (claim when it rains in your city even though your zone was unaffected).

GigShield fires a payout **only when both signals align simultaneously**:

```
TRIGGER CONDITION:

  [1] External Signal (API-sourced)
        Rainfall > 15mm/hr in worker's zone  
        OR  AQI > 350 sustained for 2+ hours  
        OR  Verified curfew/road closure in zone  

              AND

  [2] Behavioral Signal (cross-worker validation)
        > 50% of active workers in the same zone 
        went GPS-inactive within a 30-minute window
```

**Why this is architecturally fraud-resistant:**
A single worker cannot fake both signals. They cannot control whether their fellow 8 workers in Zone 7 also go inactive. The behavioral signal is derived from aggregated GPS data across all insured workers in the zone — it's a collective ground-truth signal that no individual can manipulate.

**Why this reduces false positives:**
A brief drizzle might cross the rainfall threshold but won't cause mass worker inactivity. Only genuine disruptions that actually halt work will fire both triggers together.

---

## Weekly Premium Model

### Financial Basis

| Parameter | Value |
|---|---|
| Average Q-Commerce worker weekly earning | ₹700 – ₹1,000 |
| Coverage provided (35% of weekly income) | ₹245 – ₹350 |
| Expected disruption weeks per year (high-risk zone) | 7–9 weeks |
| Expected annual payout per worker | ~₹2,100 |
| Break-even weekly premium | ~₹42 |
| Viable premium range | **₹39 – ₹89/week** |

### Zone Risk Score — Personalized Pricing

Each dark-store zone is assigned a **Zone Risk Score (ZRS)** computed from:
- Historical disruption frequency (last 24 months)
- Average AQI levels by season
- Waterlogging/flood history
- Curfew/strike incident history

```
Weekly Premium = Base Rate (₹45) × Zone Risk Multiplier (0.85 – 1.8) × Tenure Discount
```

- Zone Risk Multiplier < 1.0 → worker in a historically safe zone pays less
- Tenure Discount: workers insured for 3+ months get up to 10% off
- Result: premiums ranging from **₹39/week (low-risk zone)** to **₹89/week (high-risk zone)**

This makes pricing **fair, transparent, and actuarially defensible** — not a flat fee that overcharges safe-zone workers.

---

## AI/ML Integration

### 1. Zone Risk Scoring Model
- **Inputs:** Zone ID, historical weather data, AQI history, disruption event logs, seasonal patterns
- **Output:** Zone Risk Score (0.0 – 2.0 multiplier)
- **Model:** Gradient Boosted Trees (XGBoost) — interpretable, handles tabular data well
- **Training data:** Mock historical dataset seeded with realistic disruption patterns across 20 Indian cities

### 2. Predictive Disruption Forecasting
- **Inputs:** Real-time weather API + AQI API + historical zone disruption patterns
- **Output:** Probability of disruption in each zone for next 6–24 hours
- **Use:** Powers pre-alert notifications to workers the night before high-risk days
- **Model:** Time-series regression on weather + zone activity correlation

### 3. Behavioral Anomaly & Fraud Detection
- **GPS Consensus Validation:** Cross-checks whether claimed inactive period matches zone-wide GPS inactivity. A single worker going inactive while all others are active = flagged for review.
- **Claim Pattern Analysis:** Detects outlier claim frequency per worker vs. zone average
- **Duplicate Prevention:** Hash-based deduplication on (worker ID + zone + trigger window)
- **GPS Spoofing Detection:** Velocity checks — GPS positions updating faster than physically possible are flagged

### 4. Dynamic Payout Sizing
- Payout is not binary (full or nothing). It scales with disruption severity and duration:
  - < 2 hours disruption → 25% of weekly coverage
  - 2–5 hours → 50%
  - > 5 hours or full-day → 100% (capped)

---

## Application Workflow

```
Worker Onboarding
       │
       ▼
Zone Assignment (based on dark-store GPS)
       │
       ▼
Risk Profiling (ZRS computed for their zone)
       │
       ▼
Weekly Policy Purchase (premium displayed, UPI payment)
       │
       ▼
Continuous Monitoring Loop:
  ┌────────────────────────────────────┐
  │  External API polling (15-min)     │
  │  + GPS activity aggregation        │
  │  → Dual-trigger evaluation         │
  └────────────────────────────────────┘
       │
       ▼ (if trigger fires)
Automated Claim Initiated (zero worker action)
       │
       ▼
Fraud Validation Layer (GPS consensus + anomaly check)
       │
       ▼
Payout Processed → UPI/Wallet (target: < 5 minutes)
       │
       ▼
Worker notified + Dashboard updated
```

---

## Platform Choice: Web (Mobile-First)

We are building a **responsive web platform** optimized for mobile browsers.

**Why not a native app?**
- Workers don't want to install another app
- Web allows instant deployment and updates with zero friction
- Fully demonstrable in hackathon context without app store delays

**Why mobile-first web?**
- 90%+ of Q-Commerce workers access everything through their phone
- Minimal UI — workers need to see 3 things: their coverage status, their payout history, and their zone's current risk level. Nothing else.

---

## System Architecture

```
┌─────────────────────────────────────────────────────┐
│                   React Frontend                     │
│         (Mobile-first, Worker + Admin views)         │
└──────────────────────┬──────────────────────────────┘
                       │ REST API
┌──────────────────────▼──────────────────────────────┐
│              Node.js + Express Backend               │
│  Auth │ Policy Mgmt │ Claims Engine │ Event Handler  │
└──────┬───────────────────────────────────┬──────────┘
       │                                   │
┌──────▼──────┐                   ┌────────▼────────┐
│  Python ML  │                   │  External APIs  │
│  Microservice│                  │  Weather / AQI  │
│  (FastAPI)  │                   │  Traffic/Curfew │
│  Risk Score │                   │  (Mock/Free     │
│  Fraud Det. │                   │   tier APIs)    │
│  Predictions│                   └─────────────────┘
└──────┬──────┘
       │
┌──────▼──────────────────────────────────────────────┐
│                    Data Layer                        │
│  MySQL (users, policies, claims)                    │
│  MongoDB (GPS events, disruption logs)              │
│  Redis (real-time zone state, trigger cache)        │
└─────────────────────────────────────────────────────┘
```

---

## Core APIs

| Endpoint | Method | Purpose |
|---|---|---|
| `/register` | POST | Worker onboarding with zone assignment |
| `/login` | POST | JWT authentication |
| `/risk-score/:zoneId` | GET | Fetch Zone Risk Score |
| `/buy-policy` | POST | Purchase weekly coverage |
| `/policy/status` | GET | Active policy and coverage details |
| `/trigger-event` | POST | Internal: fires when dual-trigger condition met |
| `/claim/status/:id` | GET | Claim progress and payout status |
| `/dashboard/worker` | GET | Earnings protected, claim history |
| `/dashboard/admin` | GET | Zone analytics, fraud alerts, loss ratios |
| `/predict/disruption/:zoneId` | GET | ML prediction for next 24hr disruption risk |

---

## Parametric Triggers (Defined)

| Trigger | Threshold | Validation |
|---|---|---|
| Heavy Rainfall | > 15mm/hr sustained for 45+ min in zone | Weather API + zone worker GPS inactivity > 50% |
| Hazardous AQI | AQI > 350 for 2+ consecutive hours | AQI API + zone worker GPS inactivity > 50% |
| Curfew / Road Closure | Official notification OR traffic API shows 0 movement in zone | Mocked civic API + GPS consensus |
| Platform Outage | Delivery app API returns 0 orders in zone for 60+ min | Simulated platform API + GPS check |
| Extreme Heat | Temperature > 45°C sustained for 3+ hours | Weather API + zone inactivity signal |

---

## Fraud Detection Architecture

```
Claim Validation Pipeline:

1. GPS Consensus Check
   → Was zone-wide inactivity genuine? (>50% workers inactive)
   
2. Temporal Consistency Check  
   → Worker's inactive period aligns with trigger window?

3. Velocity Anomaly Check
   → GPS positions physically plausible? (no teleportation)

4. Historical Pattern Check
   → Worker's claim frequency vs zone average (outlier scoring)

5. Duplicate Prevention
   → Hash(workerID + zoneID + triggerTimestamp) uniqueness check

→ Score 0–100. Score > 75 = auto-approve. 50–75 = soft review. < 50 = flagged.
```

---

## Dashboard Features

### Worker View
- Active policy status and weekly coverage amount
- Current zone risk level (Low / Medium / High)
- Pre-disruption alerts for next 24 hours
- Payout history and earnings protected YTD
- Premium payment schedule

### Admin / Insurer View
- Zone-wise loss ratio and claim frequency heatmap
- Real-time disruption trigger feed
- Fraud alert queue with scoring breakdown
- Predictive analytics: next week's expected claims by zone
- Premium vs payout financial summary

---

## Tech Stack

| Layer | Technology |
|---|---|
| Frontend | React, Tailwind CSS (mobile-first) |
| Backend | Node.js, Express.js |
| ML Service | Python, FastAPI, Scikit-learn, XGBoost |
| Databases | MySQL (transactional), MongoDB (events/GPS), Redis (real-time state) |
| Auth | JWT |
| External APIs | OpenWeatherMap (free tier), WAQI (AQI), Mocked traffic/curfew |
| Payments | Razorpay Test Mode / Mock UPI |
| Deployment | Docker Compose |
| API Protocol | REST |

---

## Development Plan

### Phase 1 (Weeks 1–2): Ideation & Foundation ✅
- Finalize persona, zone model, and dual-trigger logic
- Define Zone Risk Score formula and premium range
- Design database schema and API contracts
- Set up repo structure and base project scaffolding

### Phase 2 (Weeks 3–4): Core Build
- Worker registration + zone assignment flow
- Weekly policy purchase with dynamic premium display
- Dual-trigger monitoring engine (external API + GPS aggregation)
- Automated claim initiation and payout processing (Razorpay test mode)
- ML microservice: Zone Risk Scoring + basic fraud detection

### Phase 3 (Weeks 5–6): Scale & Polish
- Predictive disruption forecasting + pre-alert notifications
- Advanced fraud detection pipeline (GPS spoofing, velocity checks)
- Full analytics dashboard (worker + admin views)
- End-to-end demo simulation: trigger fake rainstorm → auto-payout
- Final pitch deck + 5-minute demo video

---

## Risk Handling Strategy

| Event Type | Handling |
|---|---|
| Localized disruption (< 2hr) | Partial payout (25–50% of weekly coverage) |
| Full-day disruption (> 5hr) | Full weekly coverage payout (capped) |
| City-wide catastrophe (flood/lockdown) | Partial payout with platform-level cap to ensure solvency |
| Disputed claim (fraud score 50–75) | Soft manual review within 2 hours |
| Confirmed fraud (score < 50) | Claim rejected, worker account flagged |

---

## Business Viability

- **Target market:** ~8 million Q-Commerce delivery workers in India (growing 35% YoY)
- **Revenue model:** Weekly premium collection; platform takes 15–20% margin above actuarial break-even
- **Unit economics at scale:**
  - 10,000 workers × ₹55 avg premium/week = ₹5.5L/week gross premium
  - Expected payout ratio: ~55–65% → ₹3–3.5L/week in claims
  - Platform margin: ~₹1.5–2L/week before ops costs
- **Expansion path:** Q-Commerce → E-Commerce → Food Delivery → any platform-based outdoor gig work

---

## What Makes GigShield Different

| Factor | Generic Solutions | GigShield |
|---|---|---|
| Trigger logic | Single weather signal | Dual-trigger (external + behavioral consensus) |
| Fraud prevention | Listed as a feature | Architectural — cross-worker GPS makes individual fraud structurally impossible |
| Pricing | Flat city-wide rate | Zone Risk Score → fair, personalized, actuarially sound |
| Worker experience | Reactive (claim after event) | Predictive — pre-alert the night before high-risk days |
| Persona depth | Generic food delivery | Q-Commerce specific — built around dark-store zone geography |

---

## Conclusion

GigShield is not another weather-triggered payout app. It is a **zone-intelligent, behaviorally-validated, predictive income protection system** built specifically around how Q-Commerce delivery actually works — tight zones, high frequency, time-sensitive earnings.

The dual-trigger system solves fraud architecturally. The Zone Risk Score makes pricing fair. The predictive pre-alert turns insurance from a reactive safety net into a **proactive earnings management tool**.

> When gig workers are genuinely protected — not just on paper — the entire Q-Commerce ecosystem becomes more resilient, more reliable, and more human.
