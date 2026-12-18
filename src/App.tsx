import { useEffect, useState } from "react";
import {
  ArrowDown,
  ArrowUpRight,
  Aperture,
  Camera,
  Check,
  Clock3,
  Compass,
  Crosshair,
  Github,
  Download,
  MapPin,
  Navigation2,
  ShieldCheck,
} from "lucide-react";
import { BlurFade } from "./components/ui/blur-fade";
import { MagicCard } from "./components/ui/magic-card";
import { ShimmerButton } from "./components/ui/shimmer-button";
import { BentoGrid } from "./components/ui/bento-grid";

const features = [
  {
    icon: MapPin,
    number: "01",
    title: "Know exactly where",
    copy: "Keep latitude, longitude and a readable area name close to every captured moment.",
    className: "feature-large",
    visual: "coordinates",
  },
  {
    icon: Clock3,
    number: "02",
    title: "Time, remembered",
    copy: "Keep the date and time alongside the image, so the context never gets lost.",
    className: "",
    visual: "time",
  },
  {
    icon: Camera,
    number: "03",
    title: "Made for the camera",
    copy: "A camera-first experience designed around capturing photos, not managing spreadsheets.",
    className: "",
    visual: "camera",
  },
  {
    icon: Compass,
    number: "04",
    title: "A place you can revisit",
    copy: "Location context makes it easier to remember the places behind your photographs.",
    className: "feature-wide",
    visual: "map",
  },
];

function PhonePreview() {
  return (
    <div className="phone-stage" aria-label="Illustration of the Pinora camera interface">
      <div className="phone-glow" />
      <div className="orbit orbit-one" />
      <div className="orbit orbit-two" />
      <div className="phone">
        <div className="phone-island" />
        <div className="phone-topline"><span>9:41</span><span>● ● ●</span></div>
        <div className="camera-scene">
          <div className="scene-sun" />
          <div className="scene-mountain mountain-back" />
          <div className="scene-mountain mountain-front" />
          <div className="scene-lake" />
          <div className="scene-shore" />
          <div className="scene-label"><span className="label-dot" /> LIVE LOCATION</div>
          <div className="scene-crosshair"><Crosshair size={23} strokeWidth={1.4} /></div>
        </div>
        <div className="phone-controls">
          <div className="control-row"><span>PHOTO</span><span className="active-mode">LOCATION</span><span>VIDEO</span></div>
          <div className="capture-row">
            <div className="gallery-thumb"><span /></div>
            <div className="shutter"><span /></div>
            <div className="flip-camera"><Aperture size={20} /></div>
          </div>
          <div className="location-panel">
            <div className="location-heading"><MapPin size={13} /> LOCATION DETAILS <span>● LIVE</span></div>
            <strong>Dal Lake, Srinagar</strong>
            <div className="location-meta"><span>34.0837° N</span><span>74.7973° E</span></div>
            <div className="location-divider" />
            <div className="location-footer"><span><Clock3 size={11} /> 19 Dec 2026</span><span>09:41 AM</span></div>
          </div>
        </div>
      </div>
      <div className="motion-reel" aria-label="Animated Pinora location scan preview">
        <div className="reel-topline"><span>PINORA / FIELD SCAN</span><span className="reel-live"><i /> LIVE</span></div>
        <div className="reel-visual">
          <div className="reel-grid" />
          <div className="reel-contour contour-one" />
          <div className="reel-contour contour-two" />
          <div className="reel-route"><span /></div>
          <div className="reel-target"><Crosshair size={23} strokeWidth={1.35} /></div>
          <div className="reel-scanline" />
          <span className="reel-coordinate coordinate-a">34.0837° N</span>
          <span className="reel-coordinate coordinate-b">74.7973° E</span>
          <span className="reel-corner corner-a" /><span className="reel-corner corner-b" />
        </div>
        <div className="reel-footer"><span><b>DAL LAKE</b><small>SRINAGAR, KASHMIR</small></span><span className="reel-status"><i /> GPS LOCKED</span></div>
      </div>
      <div className="float-chip chip-top"><span className="chip-icon"><Crosshair size={14} /></span><span><b>GPS locked</b><small>Location detected</small></span><i /></div>
      <div className="float-chip chip-bottom"><span className="chip-icon yellow"><Check size={15} /></span><span><b>Details attached</b><small>Ready to capture</small></span></div>
      <div className="stage-caption">A little more context. A lot more meaning.</div>
    </div>
  );
}

function App() {
  const [apkUrl, setApkUrl] = useState("https://github.com/irtizah07/pinora/releases/download/v1.0.0/PINORA.apk");
  const [apkVersion, setApkVersion] = useState("v1.0.0");

  useEffect(() => {
    let active = true;
    fetch("https://api.github.com/repos/irtizah07/pinora/releases?per_page=10")
      .then((response) => {
        if (!response.ok) throw new Error("Release lookup failed");
        return response.json();
      })
      .then((releases: Array<{ tag_name: string; published_at: string; draft: boolean; assets: Array<{ name: string; browser_download_url: string }> }>) => {
        const latest = releases
          .filter((release) => !release.draft && release.assets?.some((asset) => asset.name.toLowerCase().endsWith(".apk")))
          .sort((a, b) => new Date(b.published_at).getTime() - new Date(a.published_at).getTime())[0];
        const apk = latest?.assets.find((asset) => asset.name.toLowerCase().endsWith(".apk"));
        if (active && apk) {
          setApkUrl(apk.browser_download_url);
          setApkVersion(latest.tag_name);
        }
      })
      .catch(() => undefined);
    return () => { active = false; };
  }, []);

  return (
    <main>
      <nav className="navbar shell">
        <a className="brand" href="#top" aria-label="Pinora home">
          <img src="/pinora/assets/pinora-logo.svg" alt="" />
          <span>pinora<span className="brand-period">.</span></span>
        </a>
        <div className="nav-links">
          <a href="#features">Features</a>
          <a href="#how-it-works">How it works</a>
          <a href="#about">About</a>
        </div>
        <a className="nav-cta" href="https://github.com/irtizah07/pinora" target="_blank" rel="noreferrer">
          Explore project <ArrowUpRight size={15} />
        </a>
      </nav>

      <section className="hero shell" id="top">
        <div className="hero-copy">
          <BlurFade delay={0.05}>
            <div className="eyebrow"><span className="eyebrow-pulse" /> YOUR CAMERA, WITH CONTEXT</div>
          </BlurFade>
          <BlurFade delay={0.12}>
            <h1>Every photo<br />has a <span className="yellow-text">place.</span></h1>
          </BlurFade>
          <BlurFade delay={0.2}>
            <p className="hero-description">Capture the moment. Keep the place. Pinora brings your photos and their location details together — so the story behind every shot stays with you.</p>
          </BlurFade>
          <BlurFade delay={0.28}>
            <div className="hero-actions">
              <ShimmerButton className="primary-link" href={apkUrl} target="_blank" rel="noreferrer"><Download size={16} /> Download APK <ArrowUpRight size={16} /></ShimmerButton>
              <a className="text-link" href="#features">Discover features <ArrowDown size={15} /></a>
            </div>
          </BlurFade>
          <BlurFade delay={0.36}>
            <div className="hero-proof">
              <div className="proof-icon"><MapPin size={17} /></div>
              <div><strong>More than a photograph</strong><span>Location · Coordinates · Date · Time</span></div>
            </div>
          </BlurFade>
        </div>
        <BlurFade delay={0.18} direction="left" className="hero-visual">
          <PhonePreview />
        </BlurFade>
        <div className="hero-bottom-note"><span>01 / 03</span><span className="note-line" /><span>CAPTURE WITH CONTEXT</span></div>
      </section>

      <section className="intro-strip">
        <div className="shell intro-inner">
          <span>NOT JUST WHERE YOU WENT.</span>
          <p>Remember <em>where the moment happened.</em></p>
          <span className="intro-mark">P / 01</span>
        </div>
      </section>

      <section className="section shell" id="features">
        <BlurFade>
          <div className="section-heading">
            <div><span className="section-kicker">THE PINORA DIFFERENCE</span><h2>Small details.<br /><span className="muted-heading">Bigger memories.</span></h2></div>
            <p>A photo captures what you saw. Pinora helps preserve the context around it — without getting in the way of the moment.</p>
          </div>
        </BlurFade>
        <BentoGrid className="features-grid">
          {features.map((feature, index) => {
            const Icon = feature.icon;
            return (
              <BlurFade key={feature.number} delay={index * 0.07} className={feature.className}>
                <MagicCard className="feature-card" gradientColor="rgba(250, 204, 21, .12)">
                  <div className="feature-top"><span>{feature.number} / 04</span><Icon size={20} strokeWidth={1.6} /></div>
                  <div className={`feature-art art-${feature.visual}`}>
                    {feature.visual === "coordinates" && <><div className="coord-ring ring-a" /><div className="coord-ring ring-b" /><div className="coord-cross"><Crosshair size={36} /></div><span className="coord-tag">34.0837° N / 74.7973° E</span></>}
                    {feature.visual === "time" && <div className="time-art"><span>FRI</span><strong>19</strong><small>DECEMBER 2026</small><div className="time-clock"><Clock3 size={15} /> 09:41 AM</div></div>}
                    {feature.visual === "camera" && <div className="camera-art"><div className="camera-lens"><span /></div><div className="camera-flash" /></div>}
                    {feature.visual === "map" && <><div className="map-lines" /><div className="map-route" /><div className="map-pin"><MapPin size={25} fill="currentColor" /></div><span className="map-place">DAL LAKE · SRINAGAR</span></>}
                  </div>
                  <div className="feature-copy"><h3>{feature.title}</h3><p>{feature.copy}</p></div>
                  <div className="feature-arrow"><ArrowUpRight size={16} /></div>
                </MagicCard>
              </BlurFade>
            );
          })}
        </BentoGrid>
      </section>

      <section className="workflow-section" id="how-it-works">
        <div className="shell workflow-inner">
          <BlurFade>
            <div className="workflow-heading">
              <span className="section-kicker">A SIMPLE FLOW</span>
              <h2>Focus on the moment.<br /><span className="muted-heading">Pinora keeps the details.</span></h2>
              <p>No complicated process. Just a camera experience with the information that makes a photo easier to remember.</p>
            </div>
          </BlurFade>
          <div className="steps">
            <BlurFade delay={0.08}><div className="step"><span className="step-index">01</span><div className="step-icon"><Camera size={21} /></div><h3>Open your camera</h3><p>Start with the moment you want to capture.</p></div></BlurFade>
            <div className="step-connector"><span /></div>
            <BlurFade delay={0.18}><div className="step"><span className="step-index">02</span><div className="step-icon"><Navigation2 size={21} /></div><h3>Capture the context</h3><p>Pinora brings location and time details into the picture.</p></div></BlurFade>
            <div className="step-connector"><span /></div>
            <BlurFade delay={0.28}><div className="step"><span className="step-index">03</span><div className="step-icon"><Aperture size={21} /></div><h3>Keep the memory</h3><p>Look back and remember both the photo and its place.</p></div></BlurFade>
          </div>
        </div>
      </section>

      <section className="trust-section shell" id="about">
        <BlurFade>
          <div className="trust-card">
            <div className="trust-copy"><span className="section-kicker">BUILT AROUND YOUR MOMENTS</span><h2>Useful context.<br /><span className="muted-heading">Nothing unnecessary.</span></h2><p>Pinora is designed as a focused Android camera experience. Camera and location permissions support the features you choose to use.</p><a className="text-link" href="https://github.com/irtizah07/pinora" target="_blank" rel="noreferrer">See the project on GitHub <ArrowUpRight size={15} /></a></div>
            <div className="trust-points">
              <div><ShieldCheck size={19} /><span><b>Permission-aware</b><small>Camera and location access are used for their intended features.</small></span><Check size={15} className="trust-check" /></div>
              <div><Crosshair size={19} /><span><b>Precise coordinates</b><small>Latitude and longitude alongside a readable place name.</small></span><Check size={15} className="trust-check" /></div>
              <div><Clock3 size={19} /><span><b>Time details</b><small>Date and time stay part of the photo's context.</small></span><Check size={15} className="trust-check" /></div>
            </div>
          </div>
        </BlurFade>
      </section>

      <section className="closing-section shell" id="download">
        <div className="closing-glow" />
        <BlurFade>
          <div className="closing-content">
            <div className="closing-symbol"><img src="/pinora/assets/pinora-logo.svg" alt="Pinora" /></div>
            <span className="section-kicker">THE PLACE IS PART OF THE STORY</span>
            <h2>Make every memory<br />a <span className="yellow-text">place to return to.</span></h2>
            <p>Get the latest Android build, or explore the project on GitHub.</p>
            <ShimmerButton className="primary-link" href={apkUrl} target="_blank" rel="noreferrer"><Download size={17} /> Download {apkVersion} <ArrowUpRight size={16} /></ShimmerButton>
            <a className="text-link closing-repo-link" href="https://github.com/irtizah07/pinora" target="_blank" rel="noreferrer"><Github size={15} /> View source on GitHub</a>
          </div>
        </BlurFade>
      </section>

      <footer className="footer shell">
        <a className="brand" href="#top"><img src="/pinora/assets/pinora-logo.svg" alt="" /><span>pinora<span className="brand-period">.</span></span></a>
        <span className="footer-note">CAPTURE THE MOMENT. KEEP THE PLACE.</span>
        <div className="footer-right"><span>© 2026 Pinora</span><a href="https://github.com/irtizah07/pinora" target="_blank" rel="noreferrer" aria-label="Pinora on GitHub"><Github size={17} /></a></div>
      </footer>
    </main>
  );
}

export default App;
