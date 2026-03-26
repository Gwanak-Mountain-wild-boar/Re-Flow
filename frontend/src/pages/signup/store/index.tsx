import { useEffect, useState } from "react";
import axios from "axios";
import { MapPinned, Search } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { getRegionCodeByAddress } from "@/api/region";
import { signupStore } from "@/api/auth";
import Button from "@/components/button/button";
import Header from "@/components/header";
import { ROUTES } from "@/constants/routes";
import {
  SignupFileField,
  SignupFormCard,
  SignupInfoBanner,
  SignupPageShell,
  SignupSectionTitle,
  SignupSelectField,
  SignupTextField,
} from "@/pages/signup/components";

const STORE_CATEGORY_OPTIONS = [
  { label: "음식점", value: "restaurant" },
  { label: "카페", value: "cafe" },
  { label: "마트", value: "mart" },
  { label: "편의점", value: "convenience" },
  { label: "기타", value: "etc" },
];

const DAUM_POSTCODE_SCRIPT_ID = "daum-postcode-script";
const DAUM_POSTCODE_SCRIPT_SRC =
  "//t1.daumcdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js";

interface SignupErrorResponse {
  isSuccess?: boolean;
  message?: string;
}

declare global {
  interface Window {
    daum?: {
      Postcode: new (options: {
        oncomplete: (data: {
          address: string;
          addressType: "R" | "J";
          bname: string;
          buildingName: string;
          apartment: "Y" | "N";
          zonecode: string;
        }) => void;
      }) => {
        open: () => void;
      };
    };
  }
}

const getSignupErrorMessage = (error: unknown) => {
  if (!axios.isAxiosError<SignupErrorResponse>(error)) {
    return "회원가입 중 오류가 발생했습니다.";
  }

  if (error.response?.data.message) {
    return error.response.data.message;
  }

  if (error.code === "ERR_NETWORK") {
    return "서버에 연결할 수 없습니다. 백엔드 실행 상태와 CORS 설정을 확인해주세요.";
  }

  return "회원가입 중 오류가 발생했습니다.";
};

function loadDaumPostcodeScript() {
  return new Promise<void>((resolve, reject) => {
    if (window.daum?.Postcode) {
      resolve();
      return;
    }

    const existingScript = document.getElementById(
      DAUM_POSTCODE_SCRIPT_ID,
    ) as HTMLScriptElement | null;

    if (existingScript) {
      existingScript.addEventListener("load", () => resolve(), { once: true });
      existingScript.addEventListener(
        "error",
        () => reject(new Error("failed to load daum postcode script")),
        {
          once: true,
        },
      );
      return;
    }

    const script = document.createElement("script");
    script.id = DAUM_POSTCODE_SCRIPT_ID;
    script.src = DAUM_POSTCODE_SCRIPT_SRC;
    script.async = true;
    script.onload = () => resolve();
    script.onerror = () =>
      reject(new Error("failed to load daum postcode script"));

    document.head.appendChild(script);
  });
}

function buildRoadAddress(
  address: string,
  bname: string,
  buildingName: string,
  apartment: "Y" | "N",
) {
  const extras = [bname, apartment === "Y" ? buildingName : ""]
    .filter(Boolean)
    .join(", ");
  return extras ? `${address} (${extras})` : address;
}

export default function SignupStorePage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const [category, setCategory] = useState("");
  const [address, setAddress] = useState("");
  const [zipcode, setZipcode] = useState("");
  const [account, setAccount] = useState("");
  const [pin, setPin] = useState("");
  const [documentFile, setDocumentFile] = useState<File | undefined>();
  const [documentName, setDocumentName] = useState("");
  const [isAddressSearchReady, setIsAddressSearchReady] = useState(false);
  const [addressSearchError, setAddressSearchError] = useState("");
  const [errorMessage, setErrorMessage] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    let mounted = true;

    loadDaumPostcodeScript()
      .then(() => {
        if (mounted) {
          setIsAddressSearchReady(true);
        }
      })
      .catch(() => {
        if (mounted) {
          setAddressSearchError(
            "주소 검색 스크립트를 불러오지 못했습니다. 직접 입력하거나 새로고침 후 다시 시도해주세요.",
          );
        }
      });

    return () => {
      mounted = false;
    };
  }, []);

  const handleAddressSearch = async () => {
    setAddressSearchError("");

    try {
      await loadDaumPostcodeScript();

      if (!window.daum?.Postcode) {
        throw new Error("postcode service unavailable");
      }

      new window.daum.Postcode({
        oncomplete: (data) => {
          const selectedAddress =
            data.addressType === "R"
              ? buildRoadAddress(
                  data.address,
                  data.bname,
                  data.buildingName,
                  data.apartment,
                )
              : data.address;

          setAddress(selectedAddress);
          setZipcode(data.zonecode);
        },
      }).open();
    } catch {
      setAddressSearchError(
        "주소 검색을 열지 못했습니다. 잠시 후 다시 시도해주세요.",
      );
    }
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const trimmedEmail = email.trim();
    const trimmedName = name.trim();
    const trimmedAddress = address.trim();
    const trimmedAccount = account.trim();
    const trimmedPin = pin.trim();

    if (
      !trimmedEmail ||
      !password ||
      !trimmedName ||
      !category ||
      !trimmedAddress ||
      !trimmedAccount ||
      !trimmedPin
    ) {
      setErrorMessage("필수 항목을 모두 입력해주세요.");
      return;
    }

    if (!documentFile) {
      setErrorMessage("증빙 서류 파일을 첨부해주세요.");
      return;
    }

    try {
      setIsSubmitting(true);
      setErrorMessage("");

      const regionCodeResponse = await getRegionCodeByAddress(trimmedAddress);

      const formData = new FormData();
      formData.append("email", trimmedEmail);
      formData.append("password", password);
      formData.append("name", trimmedName);
      formData.append("category", category);
      formData.append("regionCode", String(regionCodeResponse.regionCode));
      formData.append("account", trimmedAccount);
      formData.append("pin", trimmedPin);
      formData.append("document", documentFile);

      await signupStore(formData);
      navigate(ROUTES.LOGIN, { replace: true });
    } catch (error) {
      setErrorMessage(getSignupErrorMessage(error));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="가맹점 회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell>
          <SignupSectionTitle
            title="가맹점 정보를 입력해주세요"
            description="주소를 기준으로 지역 코드를 조회한 뒤, 서류와 함께 가맹점 가입 요청을 보냅니다."
          />

          <form className="space-y-6" onSubmit={handleSubmit}>
            <SignupFormCard>
              <SignupTextField
                label="이메일"
                type="email"
                value={email}
                onChange={setEmail}
                placeholder="이메일 주소를 입력해주세요"
              />
              <SignupTextField
                label="비밀번호"
                type="password"
                value={password}
                onChange={setPassword}
                placeholder="비밀번호를 입력해주세요"
              />
              <SignupTextField
                label="상호명"
                value={name}
                onChange={setName}
                placeholder="상호명을 입력해주세요"
              />
              <SignupSelectField
                label="카테고리"
                value={category}
                onChange={setCategory}
                placeholder="카테고리를 선택해주세요"
                options={STORE_CATEGORY_OPTIONS}
              />

              <div className="space-y-2.5">
                <label
                  style={{
                    fontSize: "var(--font-body)",
                    fontWeight: "var(--weight-semibold)",
                    color: "#var(--foreground)",
                  }}
                >
                  주소
                </label>
                <div className="flex items-center gap-3">
                  <div className="relative flex-1">
                    <MapPinned
                      size={16}
                      className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2"
                      style={{ color: "#8e95b2" }}
                    />
                    <input
                      value={address}
                      onChange={(event) => setAddress(event.target.value)}
                      placeholder="가맹점 주소를 입력해주세요"
                      className="input-base h-12 rounded-2xl pr-4 pl-9 text-[15px]"
                      style={{ paddingLeft: "36px", paddingRight: "16px" }}
                    />
                  </div>
                  <button
                    type="button"
                    onClick={handleAddressSearch}
                    disabled={!isAddressSearchReady && !window.daum?.Postcode}
                    className="inline-flex h-12 shrink-0 items-center justify-center gap-2 rounded-2xl border px-4 transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-60"
                    style={{
                      borderColor: "var(--input-border)",
                      background: "var(--card)",
                      color: "#var(--foreground)",
                    }}
                  >
                    <Search size={16} />
                    주소 검색
                  </button>
                </div>
                <input
                  value={zipcode}
                  onChange={(event) => setZipcode(event.target.value)}
                  placeholder="우편번호"
                  className="input-base h-12 rounded-2xl px-4 text-[15px]"
                />
                <p
                  style={{
                    fontSize: "var(--font-caption)",
                    color: addressSearchError
                      ? "var(--danger)"
                      : "var(--muted-foreground)",
                  }}
                >
                  {addressSearchError ||
                    "제출 시 입력한 주소를 기반으로 regionCode를 자동 조회합니다."}
                </p>
              </div>

              <SignupTextField
                label="계좌번호"
                value={account}
                onChange={setAccount}
                placeholder="정산받을 계좌번호를 입력해주세요"
              />
              <SignupTextField
                label="PIN 비밀번호"
                value={pin}
                onChange={setPin}
                placeholder="6자리 PIN을 입력해주세요"
                inputMode="numeric"
                helperText={
                  errorMessage ||
                  "정산 승인 등에 사용할 6자리 PIN을 설정해주세요."
                }
              />
              <SignupFileField
                label="증빙 서류 파일"
                fileName={documentName}
                accept=".pdf,.jpg,.jpeg,.png"
                helperText="사업자 등록증 등 증빙 서류 파일을 첨부해주세요."
                onChange={(file) => {
                  setDocumentFile(file);
                  setDocumentName(file?.name ?? "");
                }}
              />
            </SignupFormCard>

            <SignupInfoBanner>
              주소가 정확해야 올바른 지역 코드가 조회됩니다. 카테고리 값은
              백엔드에 등록된 가맹점 카테고리와 일치해야 합니다.
            </SignupInfoBanner>

            <Button type="submit" size="lg" fullWidth disabled={isSubmitting}>
              {isSubmitting ? "가입 중..." : "회원가입"}
            </Button>
          </form>
        </SignupPageShell>
      </div>
    </div>
  );
}
