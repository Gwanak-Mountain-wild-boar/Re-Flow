// SPDX-License-Identifier: MIT
pragma solidity ^0.8.20;

import "@openzeppelin/contracts/token/ERC20/ERC20.sol";
import "@openzeppelin/contracts/access/Ownable.sol";

/**
 * @title DonationToken (기부 전용 ERC20 토큰)
 * @dev 스마트 컨트랙트 내부적으로 기부금액의 이동을 투명하게 추적하기 위한 토큰입니다.
 * 플랫폼 (DonationPlatform) 스마트 컨트랙트가 owner 권한을 부여받아,
 * 기부/결제/정산 등의 비즈니스 로직에 따라 토큰을 발행(mint) 및 소각(burn)하도록 설계되었습니다.
 */
contract DonationToken is ERC20, Ownable {
    constructor() ERC20("Donation Token", "DNT") Ownable(msg.sender) {}

    /**
     * @dev 1토큰 = 1,000 최소단위. 즉 결제금액 1,000원 = 1.000 DNT 토큰.
     *      500원 결제 시 0.500 DNT로 소수점 단위 분할이 가능합니다.
     */
    function decimals() public pure override returns (uint8) {
        return 3;
    }

    /**
     * @dev 지정된 지갑(to)에 새로운 토큰을 발행합니다.
     * 컨트랙트의 관리자(owner, 즉 플랫폼)만 호출할 수 있습니다.
     * @param to 토큰을 받을 기부자의 지갑 주소
     * @param amount 새로 발행할 토큰의 수량
     */
    function mint(address to, uint256 amount) external onlyOwner {
        _mint(to, amount);
    }

    /**
     * @dev 플랫폼에서 대신해서 토큰을 전송합니다.
     */
    function transferByAdmin(address from, address to, uint256 amount) external onlyOwner {
        _transfer(from, to, amount);
    }

    /**
     * @dev 지정된 지갑(from)에 있는 토큰을 영구적으로 삭제(소각)합니다.
     * 상점이 정산을 통해 실제 화폐(예: 원화)로 지급받았을 때 
     * 그 가치에 해당하는 만큼의 토큰을 증발시킬 때 주로 사용됩니다.
     * @param from 토큰을 빼서 없앨 지갑 주소
     * @param amount 삭제할 토큰의 수량
     */
    function burn(address from, uint256 amount) external onlyOwner {
        _burn(from, amount);
    }
}
