import { useEffect, useState } from 'react';
import { MapPinned, Search } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import Button from '@/components/button/button';
import Header from '@/components/header';
import {
  SignupFileField,
  SignupFormCard,
  SignupInfoBanner,
  SignupPageShell,
  SignupSectionTitle,
  SignupSelectField,
  SignupTextField,
} from '@/pages/signup/components';

const STORE_CATEGORY_OPTIONS = [
  { label: '식당', value: 'restaurant' },
  { label: '카페', value: 'cafe' },
  { label: '마트', value: 'mart' },
  { label: '편의점', value: 'convenience' },
  { label: '기타', value: 'etc' },
];

const DAUM_POSTCODE_SCRIPT_ID = 'daum-postcode-script';
const DAUM_POSTCODE_SCRIPT_SRC = '//t1.daumcdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js';

declare global {
  interface Window {
    daum?: {
      Postcode: new (options: {
        oncomplete: (data: {
          address: string;
          addressType: 'R' | 'J';
          bname: string;
          buildingName: string;
          apartment: 'Y' | 'N';
          zonecode: string;
        }) => void;
      }) => {
        open: () => void;
      };
    };
  }
}

function loadDaumPostcodeScript() {
  return new Promise<void>((resolve, reject) => {
    if (window.daum?.Postcode) {
      resolve();
      return;
    }

    const existingScript = document.getElementById(DAUM_POSTCODE_SCRIPT_ID) as HTMLScriptElement | null;

    if (existingScript) {
      existingScript.addEventListener('load', () => resolve(), { once: true });
      existingScript.addEventListener('error', () => reject(new Error('failed to load daum postcode script')), {
        once: true,
      });
      return;
    }

    const script = document.createElement('script');
    script.id = DAUM_POSTCODE_SCRIPT_ID;
    script.src = DAUM_POSTCODE_SCRIPT_SRC;
    script.async = true;
    script.onload = () => resolve();
    script.onerror = () => reject(new Error('failed to load daum postcode script'));

    document.head.appendChild(script);
  });
}

function buildRoadAddress(address: string, bname: string, buildingName: string, apartment: 'Y' | 'N') {
  const extras = [bname, apartment === 'Y' ? buildingName : ''].filter(Boolean).join(', ');
  return extras ? `${address} (${extras})` : address;
}

export default function SignupStorePage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [category, setCategory] = useState('');
  const [address, setAddress] = useState('');
  const [zipcode, setZipcode] = useState('');
  const [account, setAccount] = useState('');
  const [pin, setPin] = useState('');
  const [documentName, setDocumentName] = useState('');
  const [isAddressSearchReady, setIsAddressSearchReady] = useState(false);
  const [addressSearchError, setAddressSearchError] = useState('');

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
          setAddressSearchError('주소 검색 서비스를 불러오지 못했습니다. 직접 입력은 가능합니다.');
        }
      });

    return () => {
      mounted = false;
    };
  }, []);

  const handleAddressSearch = async () => {
    setAddressSearchError('');

    try {
      await loadDaumPostcodeScript();

      if (!window.daum?.Postcode) {
        throw new Error('postcode service unavailable');
      }

      new window.daum.Postcode({
        oncomplete: (data) => {
          const selectedAddress =
            data.addressType === 'R'
              ? buildRoadAddress(data.address, data.bname, data.buildingName, data.apartment)
              : data.address;

          setAddress(selectedAddress);
          setZipcode(data.zonecode);
        },
      }).open();
    } catch {
      setAddressSearchError('주소 검색 팝업을 열지 못했습니다. 잠시 후 다시 시도해주세요.');
    }
  };

  return (
    <div className="page">
      <div className="app-screen">
        <Header title="소상공인 회원가입" onBack={() => navigate(-1)} />

        <SignupPageShell>
          <SignupSectionTitle
            title="가맹점 정보를 등록해주세요"
            description="주소 검색으로 도로명 주소를 선택하고, 이후 단계에서 지역 코드로 변환해 전송하는 흐름입니다"
          />

          <form className="space-y-6" onSubmit={(event) => event.preventDefault()}>
            <SignupFormCard>
              <SignupTextField
                label="이메일"
                type="email"
                value={email}
                onChange={setEmail}
                placeholder="이메일을 입력해주세요"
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
                label="업종"
                value={category}
                onChange={setCategory}
                placeholder="업종을 선택해주세요"
                options={STORE_CATEGORY_OPTIONS}
              />

              <div className="space-y-2.5">
                <label style={{ fontSize: 'var(--font-body)', fontWeight: 'var(--weight-semibold)', color: '#ffffff' }}>
                  주소
                </label>
                <div className="flex gap-3">
                  <div className="relative flex-1">
                    <MapPinned
                      size={18}
                      className="pointer-events-none absolute left-4 top-1/2 -translate-y-1/2"
                      style={{ color: '#8e95b2' }}
                    />
                    <input
                      value={address}
                      onChange={(event) => setAddress(event.target.value)}
                      placeholder="도로명 주소를 입력하거나 검색해주세요"
                      className="input-base h-12 rounded-2xl px-4 pl-11 text-[15px]"
                    />
                  </div>
                  <button
                    type="button"
                    onClick={handleAddressSearch}
                    disabled={!isAddressSearchReady && !window.daum?.Postcode}
                    className="inline-flex h-12 shrink-0 items-center justify-center gap-2 rounded-2xl border px-4 transition hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-60"
                    style={{ borderColor: 'var(--input-border)', background: 'var(--card)', color: '#ffffff' }}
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
                <p style={{ fontSize: 'var(--font-caption)', color: addressSearchError ? 'var(--danger)' : 'var(--muted-foreground)' }}>
                  {addressSearchError || '선택한 주소를 기준으로 실제 요청 직전에 region_code로 변환하는 흐름입니다'}
                </p>
              </div>

              <SignupTextField
                label="정산 계좌번호"
                value={account}
                onChange={setAccount}
                placeholder="정산 받을 계좌번호를 입력해주세요"
              />
              <SignupTextField
                label="PIN 번호"
                value={pin}
                onChange={setPin}
                placeholder="가맹점용 PIN을 입력해주세요"
                inputMode="numeric"
                helperText="정산 및 결제 승인 확인용 PIN입니다"
              />
              <SignupFileField
                label="사업자 증빙서류"
                fileName={documentName}
                accept=".pdf,.jpg,.jpeg,.png"
                helperText="사업자등록증 등 가맹점 확인 서류를 첨부하는 자리입니다"
                onChange={(file) => setDocumentName(file?.name ?? '')}
              />
            </SignupFormCard>

            <SignupInfoBanner>
              주소 검색 버튼으로 선택한 도로명 주소와 우편번호를 채우고, 실제 API 연결 시에는 이 주소를 기준으로 지역 코드를 계산해서 보내면 됩니다.
            </SignupInfoBanner>

            <Button type="submit" size="lg" fullWidth>
              가입하기
            </Button>
          </form>
        </SignupPageShell>
      </div>
    </div>
  );
}
