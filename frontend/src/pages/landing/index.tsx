import { useNavigate } from "react-router-dom";
import { useEffect, useRef, useState } from "react";
import Button from "@/components/button/button";
import OnboardingContent from "@/components/onboarding-content";
import { ROUTES } from "@/constants/routes";

function StatCard({
  label,
  value,
  change,
  isUp,
}: {
  label: string;
  value: string;
  change: string;
  isUp: boolean;
}) {
  return (
    <div className="card-base flex flex-col items-center p-5">
      <p
        className="mb-2 text-xs font-bold uppercase tracking-tighter"
        style={{ color: "var(--muted-foreground)" }}
      >
        {label}
      </p>
      <p
        className="mb-1 text-lg font-black"
        style={{ color: "var(--foreground)" }}
      >
        {value}
      </p>
      <p
        className="text-xs font-bold"
        style={{ color: isUp ? "var(--primary)" : "var(--muted-foreground)" }}
      >
        {isUp ? "↑" : "↓"} {change}
      </p>
    </div>
  );
}

export default function OnboardingPage() {
  const navigate = useNavigate();
  const isInitialized = useRef(false);
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const mouse = useRef({ x: 0, y: 0 });
  const heroRef = useRef<HTMLElement>(null);
  const canvasWrapRef = useRef<HTMLDivElement>(null);
  const [loginHover, setLoginHover] = useState(false);

  useEffect(() => {
    if (isInitialized.current) return;
    isInitialized.current = true;

    const handleMouseMove = (e: MouseEvent) => {
      mouse.current.x = (e.clientX / window.innerWidth) * 2 - 1;
      mouse.current.y = -(e.clientY / window.innerHeight) * 2 + 1;
    };

    let animationFrameId: number;
    let renderer: any;

    const initThree = (THREE: any) => {
      if (!canvasRef.current) return;

      const heroEl = canvasRef.current.parentElement;
      const w = heroEl?.clientWidth ?? window.innerWidth;
      const h = heroEl?.clientHeight ?? window.innerHeight;

      const scene = new THREE.Scene();
      const camera = new THREE.PerspectiveCamera(75, w / h, 0.1, 1000);
      camera.position.z = 7;

      renderer = new THREE.WebGLRenderer({
        canvas: canvasRef.current,
        alpha: true,
        antialias: true,
      });
      renderer.setSize(w, h);
      renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));

      const points: any[] = [];
      for (let i = 0; i <= 100; i++) {
        const t = (i / 100) * Math.PI * 2;
        const scale = 4.0;
        const x = (scale * Math.cos(t)) / (1 + Math.sin(t) * Math.sin(t));
        const y =
          (scale * Math.sin(t) * Math.cos(t)) / (1 + Math.sin(t) * Math.sin(t));
        const z = Math.sin(t * 2) * 0.5;
        points.push(new THREE.Vector3(x, y, z));
      }

      const curve = new THREE.CatmullRomCurve3(points);
      const geometry = new THREE.TubeGeometry(curve, 100, 0.2, 20, true);
      // 버텍스 색상 배열 생성
      const positionAttr = geometry.attributes.position;
      const colors = [];
      const colorStart = new THREE.Color(0xd693bb); // --primary
      const colorEnd = new THREE.Color(0xe8a37f); // --primary-strong

      // X축 범위 계산
      let minX = Infinity;
      let maxX = -Infinity;
      for (let i = 0; i < positionAttr.count; i++) {
        const x = positionAttr.getX(i);
        if (x < minX) minX = x;
        if (x > maxX) maxX = x;
      }

      // X 위치를 0~1로 정규화해서 색상 보간
      for (let i = 0; i < positionAttr.count; i++) {
        const x = positionAttr.getX(i);
        const t = (x - minX) / (maxX - minX);
        const color = colorStart.clone().lerp(colorEnd, t);
        colors.push(color.r, color.g, color.b);
      }

      geometry.setAttribute(
        "color",
        new THREE.Float32BufferAttribute(colors, 3),
      );

      const material = new THREE.MeshStandardMaterial({
        vertexColors: true,
        metalness: 0.3,
        roughness: 0.4,
        emissive: 0xf4dce9,
        emissiveIntensity: 0.4,
        transparent: true,
        opacity: 0.85,
      });

      const mesh = new THREE.Mesh(geometry, material);
      scene.add(mesh);

      const light1 = new THREE.PointLight(0xffffff, 1.5, 100);
      light1.position.set(5, 5, 10);
      scene.add(light1);
      scene.add(new THREE.AmbientLight(0xffffff, 0.6));

      const animate = () => {
        animationFrameId = requestAnimationFrame(animate);
        const targetX = mouse.current.y * 0.8;
        const targetY = mouse.current.x * 0.8;
        mesh.rotation.x += (targetX - mesh.rotation.x) * 0.05;
        mesh.rotation.y += (targetY - mesh.rotation.y) * 0.05;
        mesh.rotation.z += 0.005;
        renderer.render(scene, camera);
      };
      animate();
    };

    if ((window as any).THREE) {
      initThree((window as any).THREE);
    } else {
      const existingScript = document.querySelector(
        'script[src*="three.min.js"]',
      );
      if (!existingScript) {
        const script = document.createElement("script");
        script.src =
          "https://cdnjs.cloudflare.com/ajax/libs/three.js/r128/three.min.js";
        script.onload = () => initThree((window as any).THREE);
        document.head.appendChild(script);
      } else {
        existingScript.addEventListener("load", () =>
          initThree((window as any).THREE),
        );
      }
    }

    window.addEventListener("mousemove", handleMouseMove);

    return () => {
      isInitialized.current = false;
      window.removeEventListener("mousemove", handleMouseMove);
      cancelAnimationFrame(animationFrameId);
      if (renderer) {
        renderer.dispose();
      }
    };
  }, []);

  useEffect(() => {
    if (!heroRef.current || !canvasWrapRef.current) return;

    const observer = new IntersectionObserver(
      ([entry]) => {
        if (canvasWrapRef.current) {
          canvasWrapRef.current.style.opacity = entry.isIntersecting
            ? "1"
            : "0";
        }
      },
      { threshold: 0.05 },
    );

    observer.observe(heroRef.current);

    return () => observer.disconnect();
  }, []);

  return (
    <div className="min-h-[100dvh]" style={{ background: "var(--background)" }}>
      {/* Header */}
      <header
        className="sticky top-0 z-50"
        style={{
          background: "rgba(247, 245, 242, 0.94)",
          borderBottom: "1px solid var(--border)",
          boxShadow: "0 2px 10px rgba(31, 36, 51, 0.05)",
          backdropFilter: "blur(16px)",
        }}
      >
        <div className="mx-auto flex max-w-[430px] items-center justify-between px-5 py-4">
          <div
            className="flex h-12 w-12 items-center justify-center overflow-hidden rounded-2xl pointer-events-none"
            style={{
              background:
                "radial-gradient(circle at 30% 30%, rgba(255,255,255,0.95) 0%, rgba(232,211,228,0.9) 58%, rgba(214,147,187,0.58) 100%)",
              boxShadow: "0 8px 18px rgba(214, 147, 187, 0.16)",
            }}
            aria-label="Re:Flow logo"
          >
            <span
              className="text-[11px] font-bold tracking-[-0.03em]"
              style={{
                background:
                  "linear-gradient(90deg, var(--primary) 0%, var(--primary-strong) 100%)",
                WebkitBackgroundClip: "text",
                WebkitTextFillColor: "transparent",
              }}
            >
              Re:Flow
            </span>
          </div>
          <button
            type="button"
            onClick={() => navigate(ROUTES.LOGIN)}
            className="text-lg font-bold transition-all duration-150 rounded-xl px-3 py-1.5 active:bg-[rgba(214,147,187,0.28)] active:scale-95"
            style={{
              color: "var(--primary)",
              background: loginHover
                ? "rgba(214, 147, 187, 0.15)"
                : "transparent",
            }}
            onMouseEnter={() => setLoginHover(true)}
            onMouseLeave={() => setLoginHover(false)}
          >
            로그인
          </button>
        </div>
      </header>

      {/* Hero */}
      <section
        ref={heroRef}
        className="relative flex h-screen w-full items-center justify-center overflow-hidden"
      >
        <div
          ref={canvasWrapRef}
          className="fixed inset-0 z-0"
          style={{ transition: "opacity 0.6s ease" }}
        >
          <div
            className="absolute inset-0 z-10"
            style={{
              background:
                "linear-gradient(to bottom, rgba(244, 221, 236, 0.3) 0%, transparent 100%)",
            }}
          />
          <canvas
            ref={canvasRef}
            className="h-full w-full"
            style={{ pointerEvents: "none" }}
          />
        </div>

        {/* 텍스트 콘텐츠: 430px 기준 중앙 정렬 */}
        <div className="relative z-20 mx-auto w-full max-w-[430px] px-8 text-center">
          <div className="hero-text-box mb-8">
            <h1
              className="font-bold leading-[1.15] tracking-tight"
              style={{ fontSize: "42px" }}
            >
              <span className="text-gradient">Re:Flow</span>
            </h1>
          </div>

          <div
            className="mx-auto mb-12 max-w-[320px] rounded-3xl p-6"
            style={{
              background: "rgba(255, 255, 255, 0.88)",
              border: "1px solid rgba(214, 147, 187, 0.45)",
              backdropFilter: "blur(24px)",
              WebkitBackdropFilter: "blur(24px)",
              boxShadow: "0 4px 20px rgba(171, 164, 188, 0.22)",
            }}
          >
            <p
              className="font-bold leading-[1.3] tracking-tight"
              style={{
                fontSize: "22px",
                color: "var(--foreground)",
                marginBottom: "12px",
              }}
            >
              기부가 동네 상권으로
              <br />
              이어집니다
            </p>
            <p
              className="text-[14px] font-medium leading-relaxed"
              style={{ color: "var(--muted-foreground)" }}
            >
              기부 → 토큰 발행 → 가맹점 사용
              <br />
              흐름을 투명하게 확인하세요
            </p>
          </div>

          <div
            className="flex flex-col items-center gap-4"
            style={{ opacity: 0.3 }}
          >
            <div
              className="h-12 w-[1px]"
              style={{ background: "var(--muted-foreground)" }}
            />
            <p
              className="text-[9px] uppercase"
              style={{
                letterSpacing: "0.4em",
                color: "var(--muted-foreground)",
              }}
            >
              Move mouse to rotate
            </p>
          </div>
        </div>
      </section>

      <main className="relative z-10 mx-auto flex max-w-[430px] flex-col">
        <section className="relative z-30 px-5 py-12">
          <div className="grid grid-cols-3 gap-3">
            <StatCard
              label="누적 기부금"
              value="23.8억원"
              change="12%"
              isUp={true}
            />
            <StatCard
              label="기부 횟수"
              value="12.8만회"
              change="8%"
              isUp={true}
            />
            <StatCard
              label="참여 가맹점"
              value="3,217곳"
              change="15%"
              isUp={true}
            />
          </div>
        </section>

        <div className="flex flex-col gap-7 px-5 pb-12">
          <OnboardingContent />
          <div className="pb-4">
            <Button
              variant="primary"
              size="lg"
              fullWidth
              onClick={() => navigate(ROUTES.LOGIN)}
            >
              로그인하고 시작하기
            </Button>
          </div>
        </div>
      </main>
    </div>
  );
}
