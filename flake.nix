{
  description = "Development shell for umath";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";

  outputs = { nixpkgs, ... }:
    let
      systems = [ "x86_64-linux" "aarch64-linux" "x86_64-darwin" "aarch64-darwin" ];
    in {
      devShells = nixpkgs.lib.genAttrs systems (system:
        let
          pkgs = nixpkgs.legacyPackages.${system};
        in {
          default = pkgs.mkShell {
            packages = [
              pkgs.jdk25
              pkgs.jdk21
              pkgs.jdk17
              pkgs.jdk8
            ];

            env = {
              JAVA_HOME = "${pkgs.jdk25.home}";
              JDK8_HOME = "${pkgs.jdk8.home}";
              JDK17_HOME = "${pkgs.jdk17.home}";
              JDK21_HOME = "${pkgs.jdk21.home}";
              JDK25_HOME = "${pkgs.jdk25.home}";
            };
          };
        });
    };
}
